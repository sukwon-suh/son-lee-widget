package com.sukwon.sonleewidget

import android.app.Application
import com.sukwon.sonleewidget.work.RefreshScheduler

class SonLeeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RefreshScheduler.ensurePeriodic(this)
    }
}
