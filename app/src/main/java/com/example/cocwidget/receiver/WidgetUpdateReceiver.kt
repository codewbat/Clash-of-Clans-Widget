package com.example.cocwidget.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.example.cocwidget.widget.BuilderWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetUpdateReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SYNC_COMPLETE = "com.example.cocwidget.ACTION_SYNC_COMPLETE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SYNC_COMPLETE) {
            android.util.Log.d("WidgetUpdateReceiver", "Sync complete broadcast received. Updating widget...")
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    BuilderWidget().updateAll(context)
                } catch (e: Exception) {
                    android.util.Log.e("WidgetUpdateReceiver", "Failed to update widget on broadcast", e)
                }
            }
        }
    }
}
