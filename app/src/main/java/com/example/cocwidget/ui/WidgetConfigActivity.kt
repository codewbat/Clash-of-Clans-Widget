package com.example.cocwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cocwidget.data.PlayerProfile
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.data.WidgetConfigRepository
import com.example.cocwidget.ui.theme.CocWidgetTheme
import com.example.cocwidget.widget.BuilderWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.glance.appwidget.GlanceAppWidgetManager

@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var upgradeRepository: UpgradeRepository

    @Inject
    lateinit var widgetConfigRepository: WidgetConfigRepository

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set the result to CANCELED. This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        // Find the widget id from the intent.
        val intent = intent
        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            CocWidgetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WidgetConfigScreen(
                        repository = upgradeRepository,
                        onPlayerSelected = { player ->
                            saveWidgetConfig(appWidgetId, player)
                        }
                    )
                }
            }
        }
    }

    private fun saveWidgetConfig(appWidgetId: Int, player: PlayerProfile) {
        val context = this
        val resultValue = Intent()
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        
        // Save config in background scope
        kotlinx.coroutines.MainScope().launch {
             widgetConfigRepository.savePlayerTagForWidget(appWidgetId, player.tag)
             
             // Trigger update
             val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
             BuilderWidget().update(context, glanceId)
             
             setResult(RESULT_OK, resultValue)
             finish()
        }
    }
}

@Composable
fun WidgetConfigScreen(
    repository: UpgradeRepository,
    onPlayerSelected: (PlayerProfile) -> Unit
) {
    val players by repository.allPlayers.collectAsState(initial = emptyList())

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "Select Player for Widget",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (players.isEmpty()) {
            Text("No players found. Please import data in the main app first.")
        } else {
            LazyColumn {
                items(players) { player ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable { onPlayerSelected(player) },
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = player.name, style = MaterialTheme.typography.titleMedium)
                            Text(text = player.tag, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
