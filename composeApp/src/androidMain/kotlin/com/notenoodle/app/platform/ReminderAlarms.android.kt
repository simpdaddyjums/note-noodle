package com.notenoodle.app.platform

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.notenoodle.app.MainActivity
import com.notenoodle.app.OpenRequest
import com.notenoodle.app.R
import com.notenoodle.app.model.PracticeLog
import com.notenoodle.app.model.Reminders
import java.util.Calendar

/**
 * Reminders are windowed alarms (no special permission needed): each one comes within ten minutes
 * of its time, never early, so Android can batch it with other wake-ups to save battery. When one comes due, [ReminderReceiver] checks
 * whether the practice is already done today, posts the notification if not, and sets the next one.
 */
actual object ReminderAlarms {
    private const val CHANNEL = "reminders"
    internal const val LESSONS = "com.notenoodle.app.REMIND_LESSONS"
    internal const val AUTO = "com.notenoodle.app.REMIND_AUTO"
    private const val LESSONS_ID = 41
    private const val AUTO_ID = 42
    internal const val EXTRA_OPEN = "open"
    private const val ASK_CODE = 7301
    private const val WINDOW_MS = 10 * 60_000L

    private val ctx: Context get() = AppContext.context

    actual fun reschedule() {
        val prefs = Prefs()
        val r = Reminders.load(prefs)
        val now = minuteOfDay()
        set(LESSONS, LESSONS_ID, if (r.lessonsOn) r.lessonsDelay(now) else null)
        set(AUTO, AUTO_ID, if (r.autoOn) r.autoDelay(now, r.autoDone(PracticeLog.autoSeconds(prefs, localDay()))) else null)
    }

    actual fun notificationsAllowed(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        return ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    actual fun askForNotifications() {
        if (notificationsAllowed()) return
        val a = AppContext.activity
        if (Build.VERSION.SDK_INT >= 33 && a != null) a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), ASK_CODE)
    }

    /** A reminder came due: show it unless today's practice is already done, then set the next one. */
    internal fun fire(action: String?) {
        val prefs = Prefs()
        val r = Reminders.load(prefs)
        when (action) {
            LESSONS -> if (r.lessonsOn && !PracticeLog.lessonToday(prefs)) {
                notify(LESSONS_ID, "Time for a quick lesson?", "A few questions a day keeps your ear sharp.", OpenRequest.LESSONS)
            }
            AUTO -> if (r.autoOn) {
                val secs = PracticeLog.autoSeconds(prefs, localDay())
                if (!r.autoDone(secs)) {
                    val mins = secs / 60
                    val text = when {
                        r.autoGoal == 0 -> "A few minutes of hands-free practice? Put it on and listen."
                        mins == 0 -> "Today's goal is ${r.autoGoal} minutes. Put it on and listen."
                        else -> "You've done $mins of ${r.autoGoal} minutes today. ${r.autoGoal - mins} to go."
                    }
                    notify(AUTO_ID, "Time for Auto mode", text, OpenRequest.AUTO)
                }
            }
        }
        reschedule()
    }

    private fun set(action: String, code: Int, delayMinutes: Int?) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (delayMinutes == null) { am.cancel(pi); return }
        val at = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, delayMinutes)
        }
        am.setWindow(AlarmManager.RTC_WAKEUP, at.timeInMillis, WINDOW_MS, pi)
    }

    private fun notify(id: Int, title: String, text: String, open: String) {
        if (!notificationsAllowed()) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Practice reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "The daily lesson and Auto mode reminders you set in Settings"
            },
        )
        val tap = PendingIntent.getActivity(
            ctx, id,
            Intent(ctx, MainActivity::class.java).putExtra(EXTRA_OPEN, open)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(id, n) }
    }

    private fun minuteOfDay(): Int = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
}

/** Reminders coming due, and the phone restarting or changing clocks (alarms are lost or move then). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderAlarms.LESSONS, ReminderAlarms.AUTO -> ReminderAlarms.fire(intent.action)
            else -> ReminderAlarms.reschedule()
        }
    }
}
