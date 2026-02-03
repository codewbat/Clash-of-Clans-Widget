package com.example.cocwidget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.color.ColorProvider
import androidx.room.util.copy
import com.example.cocwidget.MainActivity
import com.example.cocwidget.R
import com.example.cocwidget.data.GameDataMapper
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.data.UpgradeType
import com.example.cocwidget.data.VillageType
import kotlinx.coroutines.flow.first
import com.example.cocwidget.data.UpgradeCategory
import com.example.cocwidget.data.category

class BuilderWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = UpgradeRepository(context)
        val mapper = GameDataMapper(context)
        val upgrades = repository.upgrades.first()
        val homeUpgrades = upgrades.filter { it.village == VillageType.HOME }
        val builderUpgrades = upgrades.filter { it.village == VillageType.BUILDER_BASE }
        
        val homeBuilderCount = repository.homeBuilderCount.first()
        val builderBaseCount = repository.builderBaseBuilderCount.first()

        provideContent {
            val backgroundColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1A1C1E))
            val titleColor = ColorProvider(day = Color(0xFF202124), night = Color(0xFFE8EAED))
            val sectionColor = ColorProvider(day = Color(0xFF1967D2), night = Color(0xFF8AB4F8))
            val textColor = ColorProvider(day = Color(0xFF3C4043), night = Color(0xFFE8EAED))
            val timerColor = ColorProvider(day = Color(0xFF34A853), night = Color(0xFF81C995))
            val progressTrackColor = ColorProvider(day = Color(0xFFDADCE0), night = Color(0xFF3C4043))
            val iconBgColor = ColorProvider(day = Color(0xFFE8EAED), night = Color(0xFF3C4043))

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .background(backgroundColor)
                    .cornerRadius(24.dp)
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally, // Simplified
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Builder Tracker",
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(12.dp))

                    if (upgrades.isEmpty()) {
                        Box(
                            modifier = GlanceModifier.defaultWeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No active upgrades",
                                style = TextStyle(color = textColor, fontSize = 14.sp)
                            )
                        }
                    } else {
                        LazyColumn(modifier = GlanceModifier.defaultWeight()) {
                            if (homeUpgrades.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "HOME VILLAGE",
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sectionColor
                                        ),
                                        modifier = GlanceModifier.padding(bottom = 8.dp)
                                    )
                                }
                                items(homeUpgrades) { upgrade ->
                                    val finalDataId = if (upgrade.dataId == 0) {
                                        upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                                    } else {
                                        upgrade.dataId
                                    }
                                    val displayName = if (upgrade.name.startsWith("Item ") || upgrade.name.startsWith("Unknown")) {
                                        mapper.getNameById(finalDataId, upgrade.village)
                                    } else {
                                        upgrade.name
                                    }
                                    ModernUpgradeItem(displayName, upgrade, textColor, timerColor, progressTrackColor, iconBgColor)
                                }
                            }

                            if (builderUpgrades.isNotEmpty()) {
                                item {
                                    Spacer(modifier = GlanceModifier.height(8.dp))
                                    Text(
                                        text = "BUILDER BASE",
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sectionColor
                                        ),
                                        modifier = GlanceModifier.padding(bottom = 8.dp, top = 8.dp)
                                    )
                                }
                                items(builderUpgrades) { upgrade ->
                                    val finalDataId = if (upgrade.dataId == 0) {
                                        upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                                    } else {
                                        upgrade.dataId
                                    }
                                    val displayName = if (upgrade.name.startsWith("Item ") || upgrade.name.startsWith("Unknown")) {
                                        mapper.getNameById(finalDataId, upgrade.village)
                                    } else {
                                        upgrade.name
                                    }
                                    ModernUpgradeItem(displayName, upgrade, textColor, timerColor, progressTrackColor, iconBgColor)
                                }
                            }
                        }
                    }

                    // Footer
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(progressTrackColor)) {}
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val builderActive = upgrades.count { it.type.category == UpgradeCategory.BUILDER }
                        val labActive = upgrades.count { it.type.category == UpgradeCategory.LAB }
                        val petActive = upgrades.count { it.type.category == UpgradeCategory.PET }
                        val totalBuilders = homeBuilderCount + builderBaseCount
                        
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Green Dot
                                Box(
                                    modifier = GlanceModifier
                                        .size(8.dp)
                                        .cornerRadius(4.dp)
                                        .background(Color(0xFF34A853))
                                ) {}
                                Spacer(modifier = GlanceModifier.width(6.dp))
                                Text(
                                    text = if (builderActive >= totalBuilders) "ALL BUILDERS BUSY" else "BUILDERS AVAILABLE",
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                )
                            }
                            
                            if (labActive > 0 || petActive > 0) {
                                val extraText = buildString {
                                    if (labActive > 0) append("$labActive Lab Active")
                                    if (labActive > 0 && petActive > 0) append(" • ")
                                    if (petActive > 0) append("$petActive Pet Active")
                                }
                                Text(
                                    text = extraText,
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        color = textColor
                                    ),
                                    modifier = GlanceModifier.padding(top = 2.dp, start = 14.dp)
                                )
                            }
                        }
                        
                        Text(
                            text = "$builderActive/$totalBuilders ACTIVE",
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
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
        iconBgColor: ColorProvider
    ) {
        Column(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Icon Background
                Box(
                    modifier = GlanceModifier
                        .size(32.dp)
                        .cornerRadius(16.dp)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    val iconRes = getIconResourceForType(upgrade.type)
                    Image(
                        provider = ImageProvider(iconRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(12.dp))

                Text(
                    text = name,
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                    style = TextStyle(fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Medium)
                )

                Text(
                    text = formatDuration(upgrade.startTime, upgrade.durationMinutes),
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = timerColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = upgrade.progress,
                modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                color = timerColor,
                backgroundColor = progressTrackColor
            )
        }
    }

    private fun getIconResourceForType(type: UpgradeType): Int {
        // Since Glance can't easily use VectorDrawables from Icons.Default, 
        // we should ideally have drawable resources. 
        // For now, I'll use some standard Android drawables as placeholders or just one if not found.
        // In a real app, you'd add Archer Tower icon etc. to res/drawable.
        return when (type) {
            UpgradeType.BUILDING -> android.R.drawable.ic_menu_edit
            UpgradeType.HERO -> android.R.drawable.star_on
            UpgradeType.TROOP -> android.R.drawable.ic_menu_myplaces
            UpgradeType.SPELL -> android.R.drawable.ic_menu_compass
            UpgradeType.PET -> android.R.drawable.ic_menu_view
            else -> android.R.drawable.ic_menu_help
        }
    }

    private fun formatDuration(startTime: Long, durationMinutes: Long): String {
        val endTime = startTime + (durationMinutes * 1000L * 60)
        val remaining = endTime - System.currentTimeMillis()
        if (remaining <= 0) return "Done"

        val hours = remaining / (1000 * 60 * 60)
        val minutes = (remaining / (1000 * 60)) % 60
        val days = hours / 24
        val remHours = hours % 24

        return when {
            days > 0 -> "${days}d ${remHours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
}
