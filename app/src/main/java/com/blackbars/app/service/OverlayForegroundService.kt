package com.blackbars.app.service

import android.app.Notification
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.blackbars.app.MainActivity
import com.blackbars.app.R
import com.blackbars.app.data.OverlayConfigSerializer
import com.blackbars.app.data.OverlayRepository
import com.blackbars.app.data.AppVisibilityPreferences
import com.blackbars.app.data.AppProfileRepository
import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.overlay.OverlayWindowController

/**
 * Foreground service responsible for rendering and maintaining solid black overlay windows
 * above other applications even after MainActivity is closed.
 */
class OverlayForegroundService : Service() {

    private lateinit var repository: OverlayRepository
    private lateinit var appVisibilityPreferences: AppVisibilityPreferences
    private lateinit var appProfileRepository: AppProfileRepository
    private var baseRectangles: List<OverlayRectangle> = emptyList()
    private var lastForegroundPackage: String? = null
    private var homePackage: String? = null
    private lateinit var windowController: OverlayWindowController
    private var displayManager: DisplayManager? = null
    private var isForegroundStarted = false
    private var activeRectangles: List<OverlayRectangle> = emptyList()
    private var overlaysSuppressedForApp = false
    private val appMonitor = Handler(Looper.getMainLooper())
    private val appMonitorTask = object : Runnable { override fun run() { updateVisibilityForForegroundApp(); if (OverlayServiceState.isRunning.value) appMonitor.postDelayed(this, 700L) } }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (OverlayServiceState.isRunning.value) {
                renderCurrentRectangles()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = OverlayRepository(applicationContext)
        appVisibilityPreferences = AppVisibilityPreferences(applicationContext)
        appProfileRepository = AppProfileRepository(applicationContext)
        homePackage = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        windowController = OverlayWindowController(applicationContext)
        ensureNotificationChannel(this)
        displayManager = (getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.also {
            it.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == ACTION_STOP_OVERLAYS) {
            stopOverlaysAndService()
            return START_NOT_STICKY
        }

        // A settings change only re-evaluates visibility; it must not reload or replace live rectangles.
        if (action == ACTION_REFRESH_APP_VISIBILITY) {
            updateVisibilityForForegroundApp()
            return START_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            OverlayServiceState.setError("Overlay permission is required before starting overlays.")
            stopOverlaysAndService()
            return START_NOT_STICKY
        }

        // If the OS restarted the service with null intent, respect whether user had stopped it.
        if (intent == null && !repository.isOverlaysDesiredActive()) {
            stopOverlaysAndService()
            return START_NOT_STICKY
        }

        val liveJson = intent?.getStringExtra(EXTRA_RECTANGLES_JSON)
        activeRectangles = if (!liveJson.isNullOrBlank()) {
            OverlayConfigSerializer.fromJson(liveJson)
        } else {
            repository.loadRectangles()
        }
        baseRectangles = activeRectangles

        startForegroundWithNotification()
        repository.setOverlaysDesiredActive(true)
        updateVisibilityForForegroundApp()
        renderCurrentRectangles()
        appMonitor.removeCallbacks(appMonitorTask)
        appMonitor.postDelayed(appMonitorTask, 700L)

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (OverlayServiceState.isRunning.value) {
            renderCurrentRectangles()
        }
    }

    override fun onDestroy() {
        appMonitor.removeCallbacks(appMonitorTask)
        displayManager?.unregisterDisplayListener(displayListener)
        windowController.clearAll()
        OverlayServiceState.setRunning(false, 0)
        isForegroundStarted = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification() {
        if (isForegroundStarted) return
        val notification = buildPersistentNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        isForegroundStarted = true
    }

    private fun renderCurrentRectangles() {
        if (!Settings.canDrawOverlays(this)) {
            OverlayServiceState.setError("Overlay permission was revoked.")
            stopOverlaysAndService()
            return
        }

        if (overlaysSuppressedForApp) {
            windowController.clearAll()
            OverlayServiceState.setRunning(true, 0)
            return
        }
        val result = windowController.renderRectangles(activeRectangles)
        result.fold(
            onSuccess = { count ->
                OverlayServiceState.setRunning(true, count)
            },
            onFailure = { error ->
                OverlayServiceState.setError(
                    error.localizedMessage ?: "Failed to attach overlay windows."
                )
                stopOverlaysAndService()
            }
        )
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(AppOpsManager::class.java) ?: return false
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun suppressOverlaysUntilForegroundIsKnown() {
        lastForegroundPackage = null
        if (!overlaysSuppressedForApp || windowController.activeViewCount() > 0) {
            overlaysSuppressedForApp = true
            windowController.clearAll()
            OverlayServiceState.setRunning(true, 0)
        }
    }

    private fun updateVisibilityForForegroundApp() {
        // Fail closed: without Usage Access we cannot safely know whether Home or an
        // excluded app is in front, so never leave black windows visible by guessing.
        if (!hasUsageAccess()) {
            suppressOverlaysUntilForegroundIsKnown()
            return
        }
        val usageManager = getSystemService(USAGE_STATS_SERVICE) as? UsageStatsManager
        if (usageManager == null) {
            suppressOverlaysUntilForegroundIsKnown()
            return
        }
        val now = System.currentTimeMillis()
        // On the first check (or after Usage Access was revoked), look back farther
        // to discover the currently resumed app. Later checks only need recent events.
        val queryStart = if (lastForegroundPackage == null) now - 24L * 60L * 60L * 1000L else now - 10_000L
        val events = usageManager.queryEvents(queryStart, now)
        if (events == null) {
            if (lastForegroundPackage == null) suppressOverlaysUntilForegroundIsKnown()
            return
        }
        val event = UsageEvents.Event()
        var foregroundPackage: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForeground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isForeground && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                foregroundPackage = event.packageName
            }
        }
        // Keep the last known foreground app between polling windows. If none has
        // ever been identified, hide overlays until Android provides a reliable event.
        val currentPackage = foregroundPackage ?: lastForegroundPackage
        if (currentPackage == null) {
            suppressOverlaysUntilForegroundIsKnown()
            return
        }
        // Hide overlays while configuring BlackBars itself, and for packages explicitly excluded by the user.
        val shouldSuppress = currentPackage == packageName || currentPackage == homePackage ||
            currentPackage in appVisibilityPreferences.blockedPackages()
        val packageChanged = currentPackage != lastForegroundPackage
        lastForegroundPackage = currentPackage
        if (shouldSuppress) {
            if (!overlaysSuppressedForApp || windowController.activeViewCount() > 0) {
                overlaysSuppressedForApp = true
                windowController.clearAll()
                OverlayServiceState.setRunning(true, 0)
            }
            return
        }
        if (packageChanged || overlaysSuppressedForApp) {
            overlaysSuppressedForApp = false
            activeRectangles = appProfileRepository.load(currentPackage) ?: baseRectangles
            renderCurrentRectangles()
        }
    }

    private fun stopOverlaysAndService() {
        appMonitor.removeCallbacks(appMonitorTask)
        repository.setOverlaysDesiredActive(false)
        windowController.clearAll()
        OverlayServiceState.setRunning(false, 0)
        isForegroundStarted = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildPersistentNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, OverlayForegroundService::class.java).apply {
            action = ACTION_STOP_OVERLAYS
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP_OVERLAYS,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_overlay)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                0,
                getString(R.string.action_stop_overlays),
                stopPendingIntent
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "blackbars_overlay_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 2001
        private const val REQUEST_STOP_OVERLAYS = 2002

        const val ACTION_START_OVERLAYS = "com.blackbars.app.action.START_OVERLAYS"
        const val ACTION_UPDATE_OVERLAYS = "com.blackbars.app.action.UPDATE_OVERLAYS"
        const val ACTION_STOP_OVERLAYS = "com.blackbars.app.action.STOP_OVERLAYS"
        const val ACTION_REFRESH_APP_VISIBILITY = "com.blackbars.app.action.REFRESH_APP_VISIBILITY"
        const val EXTRA_RECTANGLES_JSON = "extra_rectangles_json"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notification_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.notification_channel_description)
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun startOrUpdate(context: Context, rectangles: List<OverlayRectangle>? = null) {
            val action = if (OverlayServiceState.isRunning.value) {
                ACTION_UPDATE_OVERLAYS
            } else {
                ACTION_START_OVERLAYS
            }
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                this.action = action
                if (rectangles != null) {
                    putExtra(EXTRA_RECTANGLES_JSON, OverlayConfigSerializer.toJson(rectangles))
                }
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun refreshAppVisibility(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java).apply { action = ACTION_REFRESH_APP_VISIBILITY }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_STOP_OVERLAYS
            }
            context.startService(intent)
        }
    }
}
