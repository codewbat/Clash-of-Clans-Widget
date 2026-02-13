package com.example.cocwidget.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidgetManager
import android.appwidget.AppWidgetManager
import coil.size.Scale
import com.example.cocwidget.MainActivity
import com.example.cocwidget.R
import com.example.cocwidget.data.UpgradeCategory
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeType
import com.example.cocwidget.data.VillageType
import com.example.cocwidget.data.category
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import java.text.SimpleDateFormat
import java.util.Locale
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult

class BuilderWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        android.util.Log.d("BuilderWidget", "provideGlance at ${System.currentTimeMillis()}")

        val appContext = context.applicationContext

        val repositoryEntryPoint =
            dagger.hilt.android.EntryPointAccessors.fromApplication<com.example.cocwidget.data.UpgradeRepository.RepositoryEntryPoint>(
                appContext,
                com.example.cocwidget.data.UpgradeRepository.RepositoryEntryPoint::class.java
            )
        val repository = repositoryEntryPoint.upgradeRepository()

        val configEntryPoint =
            dagger.hilt.android.EntryPointAccessors.fromApplication<com.example.cocwidget.data.WidgetConfigRepository.EntryPoint>(
                appContext,
                com.example.cocwidget.data.WidgetConfigRepository.EntryPoint::class.java
            )
        val configRepository = configEntryPoint.widgetConfigRepository()

        val sharedDataManagerEntryPoint =
            dagger.hilt.android.EntryPointAccessors.fromApplication<com.example.cocwidget.data.SharedDataManager.SharedDataManagerEntryPoint>(
                appContext,
                com.example.cocwidget.data.SharedDataManager.SharedDataManagerEntryPoint::class.java
            )
        val sharedDataManager = sharedDataManagerEntryPoint.sharedDataManager()

        val gameDataManagerEntryPoint =
            dagger.hilt.android.EntryPointAccessors.fromApplication<com.example.cocwidget.data.GameDataManager.GameDataManagerEntryPoint>(
                appContext,
                com.example.cocwidget.data.GameDataManager.GameDataManagerEntryPoint::class.java
            )
        val gameDataManager = gameDataManagerEntryPoint.gameDataManager()
        
        val currentTime = System.currentTimeMillis()

        var activeUpgrades: List<UpgradeItem> = sharedDataManager.widgetDataFlow.value
        var lastUpdateText: String = "--:--:--"
        var totalBuilders: Int = 6

        if (activeUpgrades.isEmpty()) {
            val allUpgrades = repository.upgrades.first()
            val homeCount = repository.homeBuilderCount.first()
            val baseCount = repository.builderBaseBuilderCount.first()
            totalBuilders = homeCount + baseCount

            activeUpgrades = allUpgrades.filter {
                val endTime = it.startTime + (it.durationMinutes * 60000L)
                !it.isCompleted || (currentTime - endTime) < 60000
            }

            val lastUpdate = repository.lastWidgetUpdateTime.first()
            lastUpdateText = if (lastUpdate > 0) {
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date(lastUpdate))
            } else "--:--:--"
        } else {
            val homeCount = repository.homeBuilderCount.first()
            val baseCount = repository.builderBaseBuilderCount.first()
            totalBuilders = homeCount + baseCount

            val lastUpdate = repository.lastWidgetUpdateTime.first()
            lastUpdateText = if (lastUpdate > 0) {
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date(lastUpdate))
            } else "--:--:--"
        }

        // Configuration Logic - Move EVERYTHING inside provideGlance
        val appWidgetId = (id as? AppWidgetId)?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val playerTag = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configRepository.getPlayerTagForWidget(appWidgetId).first()
        } else null

        if (playerTag != null) {
            // Filter for specific player
            activeUpgrades = activeUpgrades.filter { it.playerTag == playerTag }
                .sortedBy { it.endTime }
        } else {
             activeUpgrades = emptyList()
        }
        
        val displayUpgrades = activeUpgrades
        val hiddenCount = 0


        // Fetch Bitmaps for Remote Images (Resize to 48px as requested)
        val imageLoader = ImageLoader(appContext)
        val imageUrls = displayUpgrades.mapNotNull { it.imageUrl }.distinct()
        
        android.util.Log.d("BuilderWidget", "Attempting to load ${imageUrls.size} unique image URLs")
        
        val imageMap = imageUrls.map { url ->
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async {
                    val request = ImageRequest.Builder(appContext)
                        .data(url)
                        .size(48) 
                        .scale(Scale.FIT)
                        .allowHardware(false)
                        .build()
                    val result = imageLoader.execute(request)
                    if (result is SuccessResult) {
                        url to result.drawable.toBitmap()
                    } else {
                        null
                    }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
            .also { map ->
                android.util.Log.d("BuilderWidget", "Successfully loaded ${map.size} images")
            }

        provideContent {
            CocGlanceTheme {
                val colors = CocGlanceTheme.colors
                Box(
                    modifier = GlanceModifier.fillMaxSize()
                        .background(colors.background)
                        .appWidgetBackground()
                        .cornerRadius(24.dp)
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>())
                ) {
                    Column(modifier = GlanceModifier.fillMaxSize()) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = "Dashboard",
                                    style = TextStyle(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.title
                                    )
                                )
                                Text(
                                    text = "Last synced: $lastUpdateText",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        color = colors.subText
                                    )
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val builderActive =
                                    activeUpgrades.count { it.type.category == UpgradeCategory.BUILDER }
                                Box(
                                    modifier = GlanceModifier
                                        .size(8.dp)
                                        .cornerRadius(4.dp)
                                        .background(
                                            if (builderActive >= totalBuilders) colors.statusBusy
                                            else colors.statusAvailable
                                        )
                                ) {}
                                Spacer(modifier = GlanceModifier.width(8.dp))
                                Text(
                                    text = "$builderActive/$totalBuilders",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.title
                                    )
                                )
                                Spacer(modifier = GlanceModifier.width(12.dp))
                                Image(
                                    provider = ImageProvider(R.drawable.ic_sync),
                                    contentDescription = "Sync",
                                    modifier = GlanceModifier
                                        .size(18.dp)
                                        .clickable(actionRunCallback<RefreshAction>())
                                )
                            }
                        }
                        
                        if (playerTag == null) {
                             Box(
                                modifier = GlanceModifier.fillMaxSize()
                                    .clickable(actionStartActivity<com.example.cocwidget.ui.WidgetConfigActivity>()),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                    Text(
                                        text = "Widget not configured",
                                        style = TextStyle(color = colors.title, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Tap to configure",
                                        style = TextStyle(color = colors.subText)
                                    )
                                }
                            }
                        } else if (displayUpgrades.isEmpty()) {
                            Box(
                                modifier = GlanceModifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No active upgrades",
                                    style = TextStyle(color = colors.subText)
                                )
                            }
                        } else {
                            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                                    val playerName = displayUpgrades.firstOrNull()?.playerName ?: "Unknown Player"
                                    
                                    item {
                                        Text(
                                            text = "$playerName ($playerTag)",
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primary
                                            ),
                                            modifier = GlanceModifier.padding(bottom = 8.dp)
                                        )
                                    }

                                    items(displayUpgrades, itemId = { it.id.hashCode().toLong() }) { upgrade ->
                                            val finalDataId = if (upgrade.dataId == 0) {
                                                upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                                            } else {
                                                upgrade.dataId
                                            }
                                            val displayName = if (upgrade.name.startsWith("Item") || upgrade.name.startsWith("Unknown")) {
                                                gameDataManager.getNameById(finalDataId)
                                            } else {
                                                upgrade.name
                                            }

                                            Column {
                                                ModernUpgradeItem(
                                                    displayName,
                                                    upgrade,
                                                    upgrade.imageUrl?.let { imageMap[it] }
                                                )
                                                Spacer(modifier = GlanceModifier.height(8.dp))
                                            }
                                    }
                                    
                                    if (hiddenCount > 0) {
                                         item {
                                             Text(
                                                 text = "+ $hiddenCount more upgrades...",
                                                 style = TextStyle(
                                                     fontSize = 12.sp,
                                                     color = colors.subText
                                                 ),
                                                 modifier = GlanceModifier.padding(top = 4.dp)
                                             )
                                         }
                                    }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        private var widgetCache: com.example.cocwidget.data.WidgetCache? = null
        private val cacheLock = Any()

        fun invalidateCache(context: Context) {
            synchronized(cacheLock) {
                widgetCache = null
                context.getSharedPreferences("widget_cache", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
                android.util.Log.d("BuilderWidget", "Widget cache invalidated explicitly.")
            }
        }
    }
}



@Composable
fun ModernUpgradeItem(
    name: String,
    upgrade: UpgradeItem,
    bitmap: Bitmap? = null
) {
    val colors = CocGlanceTheme.colors
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(colors.cardBackground)
            .cornerRadius(20.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(32.dp)
                    .cornerRadius(16.dp)
                    .background(colors.background),
                contentAlignment = Alignment.Center
            ) {
                val iconRes = getIconResourceForType(upgrade.type)
                if (bitmap != null) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = name,
                        modifier = GlanceModifier.size(24.dp)
                    )
                } else {
                    Image(
                        provider = ImageProvider(iconRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = name,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 13.sp,
                        color = colors.title,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Lvl ${upgrade.currentLevel} → ${upgrade.targetLevel}",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = colors.subText
                    )
                )
            }

            if (upgrade.isCompleted || System.currentTimeMillis() >= upgrade.endTime) {
                Text(
                    text = "Done",
                    style = TextStyle(
                        fontSize = 13.sp,
                        color = colors.title,
                        fontWeight = FontWeight.Bold
                    )
                )
            } else {
                val currentTime = System.currentTimeMillis()
                val remainingMs = upgrade.endTime - currentTime
                val oneDayMs = 86400000L

                val context = LocalContext.current
                val packageName = context.packageName
                AndroidRemoteViews(
                    remoteViews = RemoteViews(
                        packageName,
                        R.layout.widget_chronometer
                    ).apply {
                        if (remainingMs > oneDayMs) {
                            val days = remainingMs / oneDayMs
                            // Calculate a relative base for the chronometer so it only shows HH:mm:ss within the day
                            val withinDayMs = remainingMs % oneDayMs
                            val relativeChronometerBase = android.os.SystemClock.elapsedRealtime() + withinDayMs
                            
                            setChronometer(
                                R.id.widget_chronometer,
                                relativeChronometerBase,
                                "${days}d %s",
                                true
                            )
                        } else {
                            val chronometerBase = android.os.SystemClock.elapsedRealtime() + remainingMs
                            setChronometer(
                                R.id.widget_chronometer,
                                chronometerBase,
                                null,
                                true
                            )
                        }
                    },
                    modifier = GlanceModifier.wrapContentWidth().wrapContentHeight()
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(12.dp))

        // Use LinearProgressIndicator from Glance for better stability
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "${(upgrade.progress * 100).toInt()}%",
                style = TextStyle(
                    fontSize = 10.sp,
                    color = colors.subText
                )
            )
        }
        LinearProgressIndicator(
            progress = upgrade.progress.coerceIn(0f, 1f),
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = colors.primary,
            backgroundColor = colors.progressTrack
        )
    }
}

fun getIconResourceForType(type: UpgradeType): Int {
    return when (type) {
        UpgradeType.BUILDING -> android.R.drawable.ic_menu_edit
        UpgradeType.HERO -> android.R.drawable.star_on
        UpgradeType.TROOP -> android.R.drawable.ic_menu_myplaces
        UpgradeType.SPELL -> android.R.drawable.ic_menu_compass
        UpgradeType.PET -> android.R.drawable.ic_menu_view
        UpgradeType.HELPER -> android.R.drawable.ic_menu_agenda
        else -> android.R.drawable.ic_menu_help
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: androidx.glance.action.ActionParameters
    ) {
        android.util.Log.d("BuilderWidget", "MANUAL REFRESH: User clicked sync button.")
        try {
            BuilderWidget.invalidateCache(context)
            com.example.cocwidget.receiver.WidgetUpdateReceiver.sendImmediateUpdate(context)
        } catch (e: Exception) {
            android.util.Log.e("BuilderWidget", "Manual refresh failed", e)
        }
    }
}