package com.notenoodle.app

import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.notenoodle.app.platform.AppContext
import com.notenoodle.app.platform.Prefs
import com.notenoodle.app.platform.ReminderAlarms
import com.notenoodle.app.platform.applySystemBars
import com.notenoodle.app.platform.MidiInput
import com.notenoodle.app.platform.isTablet

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppContext.activity = this
        // Phones stay upright (the manifest asks for that); tablets turn freely from the first frame.
        if (isTablet(this)) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        // Match the saved look before the first frame so the status bar icons never flash the wrong shade.
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val dark = when (Prefs().get("look")) { "dark" -> true; "light" -> false; else -> systemDark }
        applySystemBars(dark)
        openFrom(intent)
        MidiInput.start(applicationContext)   // a MIDI keyboard plays the on-screen keys
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    /** A tapped reminder says which part of the app to open. */
    private fun openFrom(intent: Intent?) {
        intent?.getStringExtra(ReminderAlarms.EXTRA_OPEN)?.let { OpenRequest.target = it }
    }

    override fun onResume() {
        super.onResume()
        AppContext.activity = this
    }

    override fun onDestroy() {
        if (AppContext.activity === this) AppContext.activity = null
        super.onDestroy()
    }
}
