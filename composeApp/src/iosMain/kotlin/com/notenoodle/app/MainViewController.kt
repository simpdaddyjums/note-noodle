package com.notenoodle.app

import androidx.compose.ui.window.ComposeUIViewController
import com.notenoodle.app.platform.ReminderAlarms

/** The iOS app's only screen: the shared Compose app, hosted by iosApp's ContentView. */
fun MainViewController() = ComposeUIViewController {
    App()
}.also { ReminderAlarms.install() }
