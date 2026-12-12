package com.notenoodle.app.platform

/** True in the iPhone app: for the few places the two apps must differ (keep these rare). */
expect val isIos: Boolean

/** Tiny string key-value store: SharedPreferences on Android, NSUserDefaults on iOS. */
expect class Prefs() {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

enum class OrientationMode {
    /** Follow the phone's sensor (and its rotation lock). */
    AUTO,
    PORTRAIT,
    LANDSCAPE,
}

/** Asks the host screen to lock or free its orientation. A no-op where unsupported. */
expect fun requestOrientation(mode: OrientationMode)

/** Opens a web page in the system browser. */
expect fun openUrl(url: String)

/** Light or dark status/navigation bar icons to match the app's own look. A no-op where unsupported. */
expect fun applySystemBars(dark: Boolean)

/** Keeps the screen awake while something hands-free is running (Auto mode). A no-op where unsupported. */
expect fun keepScreenOn(on: Boolean)

/** Days since 1 Jan 1970 in the phone's own time zone: today's date, for dating saved sessions. */
expect fun localDay(): Long

/**
 * Auto mode's controls in the notification shade and on the lock screen, the way a music app shows
 * them, so a session can be paused or ended without opening the app. A no-op where unsupported.
 */
expect object SessionControls {
    /** Shows the controls, or updates them; the callbacks run on the main thread. */
    fun show(title: String, detail: String, paused: Boolean, onPauseToggle: () -> Unit, onEnd: () -> Unit)
    fun hide()
}

/**
 * Daily practice reminders as phone notifications, set from the saved [com.notenoodle.app.model.Reminders].
 * A no-op where unsupported.
 */
expect object ReminderAlarms {
    /** Sets, moves or clears the next lesson and Auto mode reminders to match what is saved. */
    fun reschedule()
    /** False when the phone is blocking this app's notifications, so reminders cannot show. */
    fun notificationsAllowed(): Boolean
    /** Asks the phone to allow notifications (Android 13 and later ask the person once). */
    fun askForNotifications()
}
