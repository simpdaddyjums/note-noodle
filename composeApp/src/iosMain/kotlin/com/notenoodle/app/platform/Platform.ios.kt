package com.notenoodle.app.platform

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationMaskAllButUpsideDown
import platform.UIKit.UIInterfaceOrientationMaskLandscape
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS
import platform.UIKit.setNeedsUpdateOfSupportedInterfaceOrientations
import platform.UIKit.setStatusBarStyle

actual val isIos: Boolean = true

actual class Prefs actual constructor() {
    private val defaults = NSUserDefaults.standardUserDefaults
    actual fun get(key: String): String? = defaults.stringForKey(key)
    actual fun put(key: String, value: String?) {
        if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, key)
    }
}

/** The orientations the app allows right now; iosApp's AppDelegate hands this to iOS. */
private var orientationMask: ULong = UIInterfaceOrientationMaskPortrait

/** Called by iosApp's AppDelegate (application(_:supportedInterfaceOrientationsFor:)). */
fun supportedOrientationMask(): ULong = orientationMask

actual fun requestOrientation(mode: OrientationMode) {
    val mask = when (mode) {
        OrientationMode.AUTO -> UIInterfaceOrientationMaskAllButUpsideDown
        OrientationMode.PORTRAIT -> UIInterfaceOrientationMaskPortrait
        OrientationMode.LANDSCAPE -> UIInterfaceOrientationMaskLandscape
    }
    if (mask == orientationMask) return
    orientationMask = mask
    UIApplication.sharedApplication.connectedScenes.forEach { scene ->
        val ws = scene as? UIWindowScene ?: return@forEach
        ws.keyWindow?.rootViewController?.setNeedsUpdateOfSupportedInterfaceOrientations()
        ws.requestGeometryUpdateWithPreferences(UIWindowSceneGeometryPreferencesIOS(interfaceOrientations = mask), errorHandler = null)
    }
}

/** Dark or light status bar text (needs UIViewControllerBasedStatusBarAppearance = NO in Info.plist). */
@Suppress("DEPRECATION")
actual fun applySystemBars(dark: Boolean) {
    UIApplication.sharedApplication.setStatusBarStyle(if (dark) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent)
}

actual fun openUrl(url: String) {
    val u = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(u, options = emptyMap<Any?, Any?>(), completionHandler = null)
}

actual fun keepScreenOn(on: Boolean) {
    UIApplication.sharedApplication.idleTimerDisabled = on
}

actual fun localDay(): Long {
    val seconds = NSDate().timeIntervalSince1970 + NSTimeZone.localTimeZone.secondsFromGMT.toDouble()
    return kotlin.math.floor(seconds / 86_400.0).toLong()
}
