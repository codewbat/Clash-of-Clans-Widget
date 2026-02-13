package com.example.cocwidget.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.cocwidget.service.WidgetSyncService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            android.util.Log.d("BootReceiver", "Boot completed, starting WidgetSyncService")
            try {
                WidgetSyncService.start(context)
            } catch (e: Exception) {
                android.util.Log.e("BootReceiver", "Failed to start sync service on boot", e)
            }
        }
    }
}
