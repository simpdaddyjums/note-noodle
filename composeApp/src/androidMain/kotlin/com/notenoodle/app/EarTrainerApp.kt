package com.notenoodle.app

import android.app.Application
import com.notenoodle.app.platform.AppContext

class EarTrainerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContext.app = this
    }
}
