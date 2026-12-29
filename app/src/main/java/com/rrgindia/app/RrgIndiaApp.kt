package com.rrgindia.app

import android.app.Application
import com.rrgindia.app.widget.RrgWidgetUpdater

class RrgIndiaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RrgWidgetUpdater.updateAll(this)
    }
}
