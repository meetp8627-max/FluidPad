package com.padlink.app

import android.app.Application

class PadLinkApplication : Application() {
    /** One controller for the whole process, shared by the activity and the background service. */
    val hid: HidController by lazy { HidController(this) }

    override fun onCreate() {
        super.onCreate()
        Prefs.load(this)
    }
}
