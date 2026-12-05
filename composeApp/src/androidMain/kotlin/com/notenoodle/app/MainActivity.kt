package com.notenoodle.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.content.res.Configuration
import com.notenoodle.app.platform.AppContext
import com.notenoodle.app.platform.Prefs
import com.notenoodle.app.platform.applySystemBars

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppContext.activity = this
        // Match the saved look before the first frame so the status bar icons never flash the wrong shade.
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val dark = when (Prefs().get("look")) { "dark" -> true; "light" -> false; else -> systemDark }
        applySystemBars(dark)
        setContent { App() }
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
