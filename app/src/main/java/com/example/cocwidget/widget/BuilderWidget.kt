package com.example.cocwidget.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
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
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.cocwidget.MainActivity
import com.example.cocwidget.data.GameDataMapper
import com.example.cocwidget.data.UpgradeCategory
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.data.UpgradeType
import com.example.cocwidget.data.VillageType
import com.example.cocwidget.data.category
import kotlinx.coroutines.flow.first

class BuilderWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        android.util.Log.d("BuilderWidget", "provideGlance at ${System.currentTimeMillis()}")
        
        // Use Hilt EntryPoint to get the singleton repository (fixes constructor error)
        val appContext = context.applicationContext ?: context
        val repository = dagger.hilt.android.EntryPointAccessors.fromApplication(
            appContext,
            com.example.cocwidget.data.UpgradeRepository.RepositoryEntryPoint::class.java
        ).upgradeRepository()
        
        val mapper = GameDataMapper(context)
        
        val allUpgrades = repository.upgrades.first()
        val lastUpdate = repository.lastWidgetUpdateTime.first()
        val currentTime = System.currentTimeMillis()
        
        val lastUpdateText = if (lastUpdate > 0) {
            val format = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            format.format(java.util.Date(lastUpdate))
        } else "--:--:--"
        
        // Filter active upgrades or recently completed ones (within 1 minute)
        val activeUpgrades = allUpgrades.filter { 
            val endTime = it.startTime + (it.durationMinutes * 60000L)
            !it.isCompleted || (currentTime - endTime) < 60000 
        }
        
        val homeUpgrades = activeUpgrades.filter { it.village == VillageType.HOME }
        val builderUpgrades = activeUpgrades.filter { it.village == VillageType.BUILDER_BASE }
        
        android.util.Log.d("BuilderWidget", "Data passing to widget: Total Active=${activeUpgrades.size}, Home=${homeUpgrades.size}, BuilderBase=${builderUpgrades.size}")
        
        homeUpgrades.forEach { 
             android.util.Log.d("BuilderWidget", "DISPLAYING [HOME]: ${it.name} (Lvl ${it.currentLevel} -> ${it.targetLevel}) Ends in ${it.durationMinutes}m")
        }
        builderUpgrades.forEach { 
             android.util.Log.d("BuilderWidget", "DISPLAYING [BUILDER_BASE]: ${it.name} (Lvl ${it.currentLevel} -> ${it.targetLevel}) Ends in ${it.durationMinutes}m")
        }
        
        val homeBuilderCount = repository.homeBuilderCount.first()
        val builderBaseCount = repository.builderBaseBuilderCount.first()

        // UI Colors using Glance ColorProvider
        val backgroundColor = ColorProvider(day = Color(0xFF0F172A), night = Color(0xFF0F172A))
        val cardBgColor = ColorProvider(day = Color(0xFF1E293B), night = Color(0xFF1E293B))
        val primaryColor = ColorProvider(day = Color(0xFF4285F4), night = Color(0xFF4285F4))
        val titleColor = ColorProvider(day = Color.White, night = Color.White)
        val subTextColor = ColorProvider(day = Color(0xFF94A3B8), night = Color(0xFF94A3B8))
        val progressTrackColor = ColorProvider(day = Color(0xFF334155), night = Color(0xFF334155))

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .background(backgroundColor)
                    .cornerRadius(24.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = "Dashboard",
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                            )
                            Text(
                                text = "Empire Overview",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    color = subTextColor
                                )
                            )
                        }
                        
                        Box(
                            modifier = GlanceModifier
                                .size(32.dp)
                                .cornerRadius(16.dp)
                                .background(cardBgColor)
                                .clickable(actionRunCallback<RefreshAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(android.R.drawable.ic_menu_rotate),
                                contentDescription = "Sync",
                                modifier = GlanceModifier.fillMaxSize()
                            )
                        }
                    }

                    if (activeUpgrades.isEmpty()) {
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxWidth()
                                .background(cardBgColor)
                                .cornerRadius(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No Active Upgrades",
                                style = TextStyle(color = subTextColor, fontSize = 14.sp)
                            )
                        }
                    } else {
                        Box(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
                            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                                // Group by Player Tag
                                val groupedUpgrades = activeUpgrades.groupBy { it.playerTag.ifEmpty { "Unknown" } }
                                
                                groupedUpgrades.forEach { (tag, upgrades) ->
                                    val playerName = upgrades.firstOrNull()?.playerName?.ifEmpty { "Unknown Player" } ?: "Unknown Player"
                                    
                                    // Player Header
                                    item {
                                        Spacer(modifier = GlanceModifier.height(12.dp))
                                        Column(modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                            Text(
                                                text = if (tag == "Unknown") "Unknown Tag" else tag, 
                                                style = TextStyle(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = primaryColor
                                                )
                                            )
                                            if (playerName != "Unknown Player" && playerName.isNotEmpty()) {
                                                Text(
                                                    text = playerName, 
                                                    style = TextStyle(
                                                        fontSize = 11.sp,
                                                        color = subTextColor
                                                    )
                                                )
                                            }
                                            Spacer(modifier = GlanceModifier.height(4.dp))
                                        }
                                    }

                                    // Filter Items for this player
                                    val homeUpgrades = upgrades.filter { it.village == VillageType.HOME }
                                    val builderUpgrades = upgrades.filter { it.village == VillageType.BUILDER_BASE }

                                    // Home Village
                                    if (homeUpgrades.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = "Home Village",
                                                modifier = GlanceModifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = TextStyle(
                                                    fontSize = 12.sp, // Smaller section header
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor
                                                )
                                            )
                                        }
                                        items(homeUpgrades, itemId = { it.id.hashCode().toLong() }) { upgrade ->
                                            val finalDataId = if (upgrade.dataId == 0) {
                                                upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                                            } else {
                                                upgrade.dataId
                                            }
                                            val displayName = if (upgrade.name.startsWith("Item") || upgrade.name.startsWith("Unknown")) {
                                                mapper.getNameById(finalDataId, upgrade.village)
                                            } else {
                                                upgrade.name
                                            }
                                            
                                            Column {
                                                ModernUpgradeItem(displayName, upgrade, titleColor, primaryColor, progressTrackColor, cardBgColor, subTextColor, backgroundColor)
                                                Spacer(modifier = GlanceModifier.height(12.dp))
                                            }
                                        }
                                    }

                                    // Builder Base
                                    if (builderUpgrades.isNotEmpty()) {
                                        item {
                                            Spacer(modifier = GlanceModifier.height(4.dp))
                                            Text(
                                                text = "Builder Base",
                                                modifier = GlanceModifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = TextStyle(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor
                                                )
                                            )
                                        }
                                        items(builderUpgrades, itemId = { it.id.hashCode().toLong() }) { upgrade ->
                                            val finalDataId = if (upgrade.dataId == 0) {
                                                upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                                            } else {
                                                upgrade.dataId
                                            }
                                            val displayName = if (upgrade.name.startsWith("Item") || upgrade.name.startsWith("Unknown")) {
                                                mapper.getNameById(finalDataId, upgrade.village)
                                            } else {
                                                upgrade.name
                                            }

                                            Column {
                                                ModernUpgradeItem(displayName, upgrade, titleColor, primaryColor, progressTrackColor, cardBgColor, subTextColor, backgroundColor)
                                                Spacer(modifier = GlanceModifier.height(12.dp))
                                            }
                                        }
                                    }
                                }
                                item {
                                    Spacer(modifier = GlanceModifier.height(12.dp))
                                }
                            }
                        }
                    }

                    // Footer
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val builderActive = activeUpgrades.count { it.type.category == UpgradeCategory.BUILDER }
                        val totalBuilders = homeBuilderCount + builderBaseCount
                        
                        Row(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = GlanceModifier
                                    .size(8.dp)
                                    .cornerRadius(4.dp)
                                    .background(if (builderActive >= totalBuilders) ColorProvider(day = Color(0xFFF9AB00), night = Color(0xFFF9AB00)) else ColorProvider(day = Color(0xFF34A853), night = Color(0xFF34A853)))
                            ) {}
                            Spacer(modifier = GlanceModifier.width(8.dp))
                            Text(
                                text = if (builderActive >= totalBuilders) "ALL BUILDERS BUSY" else "BUILDERS AVAILABLE",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = subTextColor
                                )
                            )
                        }
                        
                        Text(
                            text = "SYNC: $lastUpdateText | $builderActive/$totalBuilders ACTIVE",
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                        )
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun ModernUpgradeItem(
        name: String,
        upgrade: UpgradeItem,
        textColor: ColorProvider,
        timerColor: ColorProvider,
        progressTrackColor: ColorProvider,
        cardBgColor: ColorProvider,
        subTextColor: ColorProvider,
        backgroundColor: ColorProvider
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(cardBgColor)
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
                        .background(backgroundColor),
                    contentAlignment = Alignment.Center
                ) {
                    val iconRes = getIconResourceForType(upgrade.type)
                    Image(
                        provider = ImageProvider(iconRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(10.dp))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = name,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Level ${upgrade.currentLevel} → ${upgrade.targetLevel}",
                        style = TextStyle(fontSize = 10.sp, color = subTextColor)
                    )
                    Text(
                        text = "Done: " + formatCompletionTime(upgrade.endTime),
                        style = TextStyle(fontSize = 10.sp, color = subTextColor)
                    )
                }

                Text(
                    text = formatDuration(upgrade.startTime, upgrade.durationMinutes),
                    style = TextStyle(
                        fontSize = 13.sp,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

    private fun getIconResourceForType(type: UpgradeType): Int {
        return when (type) {
            UpgradeType.BUILDING -> android.R.drawable.ic_menu_edit
            UpgradeType.HERO -> android.R.drawable.star_on
            UpgradeType.TROOP -> android.R.drawable.ic_menu_myplaces
            UpgradeType.SPELL -> android.R.drawable.ic_menu_compass
            UpgradeType.PET -> android.R.drawable.ic_menu_view
            else -> android.R.drawable.ic_menu_help
        }
    }

    private fun formatCompletionTime(endTime: Long): String {
        val date = java.util.Date(endTime)
        val format = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault())
        return format.format(date)
    }

    private fun formatDuration(startTime: Long, durationMinutes: Long): String {
        val currentTime = System.currentTimeMillis()
        val endTime = startTime + (durationMinutes * 60000L) // Convert minutes to milliseconds
        val remaining = endTime - currentTime
        
        if (remaining <= 0) return "Done"
        
        val seconds = remaining / 1000
        val days = seconds / 86400
        val hours = (seconds % 86400) / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${secs}s"
            else -> "${secs}s"
        }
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
            com.example.cocwidget.receiver.WidgetUpdateReceiver.sendImmediateUpdate(context)
            android.util.Log.d("BuilderWidget", "Manual refresh broadcast sent.")
        } catch (e: Exception) {
            android.util.Log.e("BuilderWidget", "Manual refresh failed", e)
        }
    }
}
