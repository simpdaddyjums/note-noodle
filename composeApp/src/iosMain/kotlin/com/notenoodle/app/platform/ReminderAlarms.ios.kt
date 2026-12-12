package com.notenoodle.app.platform

import com.notenoodle.app.model.PracticeLog
import com.notenoodle.app.model.Reminders
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitSecond
import platform.Foundation.NSDate
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * iOS can't run app code when a reminder comes due, so instead of one alarm at a time (as on Android)
 * the next week of daily reminders is queued as local notifications, leaving out today's once its
 * goal is met. The queue is rebuilt whenever the app opens, a setting changes or
 * some practice is done.
 */
actual object ReminderAlarms {
    private const val PREFIX = "reminder."
    private const val DAYS = 7
    /** iOS keeps at most 64 pending notifications per app. */
    private const val MAX_PENDING = 60

    private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    /** Last known answer from iOS; refreshed in the background each time it's asked for. */
    private var allowed = true
    private var undecided = true

    /** Shows reminders while the app is open too; opening one opens the app. */
    private val listener = object : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            withCompletionHandler()
        }

        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) = withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound)
    }

    /** Called once at launch, before a tapped reminder can arrive. */
    fun install() {
        center.delegate = listener
        refreshAllowed()
    }

    private fun refreshAllowed() {
        center.getNotificationSettingsWithCompletionHandler { s ->
            val status = s?.authorizationStatus
            dispatch_async(dispatch_get_main_queue()) {
                undecided = status == UNAuthorizationStatusNotDetermined
                allowed = undecided || status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional || status == UNAuthorizationStatusEphemeral
            }
        }
    }

    /** False only once the person has said no to notifications (before they're asked, it's true). */
    actual fun notificationsAllowed(): Boolean {
        refreshAllowed()
        return allowed
    }

    /** Shows iOS's "allow notifications?" question; iOS only ever shows it once. */
    actual fun askForNotifications() {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ ->
            refreshAllowed()
            dispatch_async(dispatch_get_main_queue()) { queue() }
        }
    }

    actual fun reschedule() {
        val r = Reminders.load(Prefs())
        if (r.on && undecided) askForNotifications() else queue()
    }

    private fun queue() {
        val prefs = Prefs()
        val r = Reminders.load(prefs)
        center.getPendingNotificationRequestsWithCompletionHandler { pending ->
            val ours = pending.orEmpty().mapNotNull { (it as? UNNotificationRequest)?.identifier?.takeIf { id -> id.startsWith(PREFIX) } }
            center.removePendingNotificationRequestsWithIdentifiers(ours)
            dispatch_async(dispatch_get_main_queue()) { add(r, prefs) }
        }
    }

    private fun add(r: Reminders, prefs: Prefs) {
        if (!r.on) return
        val cal = NSCalendar.currentCalendar
        val now = NSDate()
        val nowSec = cal.component(NSCalendarUnitHour, now) * 3600 + cal.component(NSCalendarUnitMinute, now) * 60 + cal.component(NSCalendarUnitSecond, now)
        val today = localDay()
        val secsToday = PracticeLog.seconds(prefs, today)
        val doneToday = r.done(secsToday, PracticeLog.practised(prefs, today))
        val times = buildList {
            add(r.at)
            if (r.nudging) { var t = r.at + r.every; while (t <= r.nudgeUntil) { add(t); t += r.every } }
        }
        // (id, seconds from now, text) for the next week, leaving out today's once its goal is met
        val plan = (0 until DAYS).filterNot { it == 0 && doneToday }.flatMap { day ->
            times.mapIndexed { i, minute ->
                Triple("$PREFIX$day.$i", day * 86_400L + minute * 60L - nowSec, r.message(if (day == 0) secsToday / 60 else 0))
            }
        }
        plan.filter { it.second > 0 }.sortedBy { it.second }.take(MAX_PENDING).forEach { (id, inSeconds, text) ->
            val content = UNMutableNotificationContent().apply {
                setTitle(Reminders.TITLE)
                setBody(text)
                setSound(UNNotificationSound.defaultSound)
            }
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(inSeconds.toDouble(), repeats = false)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id, content, trigger), withCompletionHandler = null)
        }
    }
}
