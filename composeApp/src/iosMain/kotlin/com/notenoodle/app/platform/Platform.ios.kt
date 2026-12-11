package com.notenoodle.app.platform

import platform.Foundation.NSUserDefaults

actual class Prefs actual constructor() {
    private val defaults = NSUserDefaults.standardUserDefaults
    actual fun get(key: String): String? = defaults.stringForKey(key)
    actual fun put(key: String, value: String?) {
        if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, key)
    }
}

/** iOS: orientation is driven by the hosting view controller's supportedInterfaceOrientations. No-op here. */
actual fun requestOrientation(mode: OrientationMode) {}

/** iOS: the status bar style comes from the hosting view controller; nothing to do here. */
actual fun applySystemBars(dark: Boolean) {}

actual fun openUrl(url: String) {
    platform.Foundation.NSURL.URLWithString(url)?.let { platform.UIKit.UIApplication.sharedApplication.openURL(it) }
}

actual fun keepScreenOn(on: Boolean) {
    platform.UIKit.UIApplication.sharedApplication.idleTimerDisabled = on
}

actual fun localDay(): Long {
    val seconds = platform.Foundation.NSDate().timeIntervalSince1970 + platform.Foundation.NSTimeZone.localTimeZone.secondsFromGMT
    return kotlin.math.floor(seconds / 86_400.0).toLong()
}

actual object SessionControls {
    actual fun show(title: String, detail: String, paused: Boolean, onPauseToggle: () -> Unit, onEnd: () -> Unit) {}
    actual fun hide() {}
}

/** Reminders are Android-only for now; on iOS they would use UNUserNotificationCenter. */
actual object ReminderAlarms {
    actual fun reschedule() {}
    actual fun notificationsAllowed(): Boolean = true
    actual fun askForNotifications() {}
}
