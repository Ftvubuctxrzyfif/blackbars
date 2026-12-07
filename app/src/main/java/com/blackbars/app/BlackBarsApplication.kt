package com.blackbars.app

import android.app.Application
import com.blackbars.app.service.OverlayForegroundService

class BlackBarsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        OverlayForegroundService.ensureNotificationChannel(this)
    }
}
