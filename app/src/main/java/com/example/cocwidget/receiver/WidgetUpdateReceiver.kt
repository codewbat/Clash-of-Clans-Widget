package com.example.cocwidget.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.cocwidget.service.WidgetManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class WidgetUpdateReceiver : BroadcastReceiver() {
    @Inject
    lateinit var widgetManager: WidgetManager
    
    companion object {
        const val ACTION_UPDATE_WIDGET = "com.example.cocwidget.ACTION_UPDATE_WIDGET"
        
        fun sendUpdateRequest(context: Context) {
            val intent = Intent(context, WidgetUpdateReceiver::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            context.sendBroadcast(intent)
        }

        // Backward compatibility
        const val ACTION_SYNC_COMPLETE = "com.example.cocwidget.ACTION_SYNC_COMPLETE"
        const val ACTION_IMMEDIATE_UPDATE = "com.example.cocwidget.ACTION_IMMEDIATE_UPDATE"
        
        fun sendImmediateUpdate(context: Context) {
            sendUpdateRequest(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_UPDATE_WIDGET -> {
                android.util.Log.d("WidgetUpdateReceiver", "Widget update requested")
                widgetManager.updateWidget(immediate = true)
            }
            
            // Keep backward compatibility
            ACTION_SYNC_COMPLETE,
            ACTION_IMMEDIATE_UPDATE,
            "com.example.cocwidget.ACTION_DATA_CHANGED" -> {
                android.util.Log.d("WidgetUpdateReceiver", "Legacy update action: ${intent.action}")
                
                 val extras = intent.extras
                if (extras != null) {
                    extras.keySet().forEach { key ->
                        android.util.Log.d("WidgetUpdateReceiver", "Intent Extra: $key = ${extras.get(key)}")
                    }
                } else {
                    android.util.Log.d("WidgetUpdateReceiver", "Intent has NO extras/payload.")
                }
                
                widgetManager.updateWidget(immediate = true)
            }
        }
    }
}
