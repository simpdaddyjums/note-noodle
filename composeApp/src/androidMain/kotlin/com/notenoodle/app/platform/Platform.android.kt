package com.notenoodle.app.platform

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.core.view.WindowCompat

object AppContext {
    lateinit var app: Application
    @Volatile var activity: Activity? = null
    val context: Context get() = app
}

actual class Prefs actual constructor() {
    private val sp = AppContext.context.getSharedPreferences("eartrainer", Context.MODE_PRIVATE)
    actual fun get(key: String): String? = sp.getString(key, null)
    actual fun put(key: String, value: String?) {
        sp.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}

actual val isIos: Boolean = false

actual fun requestOrientation(mode: OrientationMode) {
    val a = AppContext.activity ?: return
    a.requestedOrientation = when (mode) {
        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
    }
}

actual fun applySystemBars(dark: Boolean) {
    val a = AppContext.activity ?: return
    val c = WindowCompat.getInsetsController(a.window, a.window.decorView)
    c.isAppearanceLightStatusBars = !dark
    c.isAppearanceLightNavigationBars = !dark
}

actual fun openUrl(url: String) {
    val a = AppContext.activity ?: return
    runCatching { a.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
}

actual fun keepScreenOn(on: Boolean) {
    val a = AppContext.activity ?: return
    a.runOnUiThread {
        val flag = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (on) a.window.addFlags(flag) else a.window.clearFlags(flag)
    }
}

actual fun localDay(): Long {
    val now = System.currentTimeMillis()
    return Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
}
