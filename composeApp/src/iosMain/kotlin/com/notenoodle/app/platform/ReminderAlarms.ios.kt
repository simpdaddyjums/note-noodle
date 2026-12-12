package com.notenoodle.app.platform

import com.notenoodle.app.OpenRequest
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
 * the next week of reminders is queued as local notifications, leaving out any that today's practice
 * has already made unnecessary. The queue is rebuilt whenever the app opens, a setting changes or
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

    /** Opens the right screen when a reminder is tapped, and shows reminders while the app is open too. */
    private val listener = object : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            val open = didReceiveNotificationResponse.notification.request.content.userInfo["open"] as? String
            dispatch_async(dispatch_get_main_queue()) { if (open != null) OpenRequest.target = open }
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
        if (r.anyOn && undecided) askForNotifications() else queue()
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

    private class Planned(val id: String, val inSeconds: Long, val title: String, val text: String, val open: String)

    private fun add(r: Reminders, prefs: Prefs) {
        if (!r.anyOn) return
        val cal = NSCalendar.currentCalendar
        val now = NSDate()
        val nowSec = cal.component(NSCalendarUnitHour, now) * 3600 + cal.component(NSCalendarUnitMinute, now) * 60 + cal.component(NSCalendarUnitSecond, now)
        val lessonDone = PracticeLog.lessonToday(prefs)
        val autoSecs = PracticeLog.autoSeconds(prefs, localDay())
        val autoDone = r.autoDone(autoSecs)
        val plan = ArrayList<Planned>()
        fun at(day: Int, minute: Int) = day * 86_400L + minute * 60L - nowSec
        for (day in 0 until DAYS) {
            if (r.lessonsOn && !(day == 0 && lessonDone)) {
                plan += Planned("${PREFIX}lessons.$day", at(day, r.lessonsAt), "Time for a quick lesson?", "A few questions a day keeps your ear sharp.", OpenRequest.LESSONS)
            }
            if (r.autoOn && !(day == 0 && autoDone)) {
                val times = buildList {
                    add(r.autoAt)
                    if (r.nudging) { var t = r.autoAt + r.autoEvery; while (t <= r.nudgeUntil) { add(t); t += r.autoEvery } }
                }
                times.forEachIndexed { i, minute ->
                    val mins = if (day == 0) autoSecs / 60 else 0
                    val text = when {
                        r.autoGoal == 0 -> "A few minutes of hands-free practice? Put it on and listen."
                        mins == 0 -> "Today's goal is ${r.autoGoal} minutes. Put it on and listen."
                        else -> "You've done $mins of ${r.autoGoal} minutes today. ${r.autoGoal - mins} to go."
                    }
                    plan += Planned("${PREFIX}auto.$day.$i", at(day, minute), "Time for Auto mode", text, OpenRequest.AUTO)
                }
            }
        }
        plan.filter { it.inSeconds > 0 }.sortedBy { it.inSeconds }.take(MAX_PENDING).forEach { p ->
            val content = UNMutableNotificationContent().apply {
                setTitle(p.title)
                setBody(p.text)
                setSound(UNNotificationSound.defaultSound)
                setUserInfo(mapOf("open" to p.open))
            }
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(p.inSeconds.toDouble(), repeats = false)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(p.id, content, trigger), withCompletionHandler = null)
        }
    }
}
