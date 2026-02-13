package com.example.cocwidget.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.glance.appwidget.updateAll
import com.example.cocwidget.widget.BuilderWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class WidgetSyncService : Service() {
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var isLoopRunning = false

    @Inject
    lateinit var widgetManager: com.example.cocwidget.service.WidgetManager

    companion object {
        private const val CHANNEL_ID = "widget_sync_channel"
        private const val NOTIFICATION_ID = 101

        fun start(context: Context) {
            val intent = Intent(context, WidgetSyncService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                // Android 12+ (S) restriction: Cannot start foreground service from background
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                    android.util.Log.e("WidgetSyncService", "BLOCKED: Cannot start foreground service from background", e)
                } else {
                    android.util.Log.e("WidgetSyncService", "Failed to start service", e)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WidgetSyncService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        startSyncLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startSyncLoop() {
        if (isLoopRunning) return
        isLoopRunning = true
        
        serviceScope.launch {
            while (isActive) {
                try {
                    widgetManager.updateWidget()
                } catch (e: Exception) {
                    android.util.Log.e("WidgetSyncService", "Loop update failed", e)
                }
                delay(60000) // 1-minute refresh. Fixes "stuck" timers at day boundaries. ⚓⏱️
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Widget Sync Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Running live countdown for widget"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CocWidget Live")
            .setContentText("Syncing live countdown to widget")
            .setSmallIcon(android.R.drawable.ic_menu_rotate)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        isLoopRunning = false
    }
}
