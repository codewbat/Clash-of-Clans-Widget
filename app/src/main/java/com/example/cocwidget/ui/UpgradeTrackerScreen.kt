package com.example.cocwidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.cocwidget.widget.BuilderWidget
import androidx.glance.appwidget.updateAll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cocwidget.data.GameDataMapper
import com.example.cocwidget.data.VillageDataParser
import com.example.cocwidget.data.VillageDataParser.ParsedUpgrade
import com.example.cocwidget.data.VillageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch


@Composable
fun UpgradeTrackerScreen(
    viewModel: com.example.cocwidget.ui.BuilderViewModel,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mapper by remember { mutableStateOf<GameDataMapper?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    
    // Persistence - This is the original raw JSON if needed
    val savedJson by viewModel.villageJson.collectAsState()
    // Processed upgrades from Repository
    val repositoryUpgrades by viewModel.upgrades.collectAsState()
    // ADD THIS LINE
    // UI State
    var showJsonDialog by remember { mutableStateOf(false) }

    // Load Mapper Asynchronously
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val newMapper = GameDataMapper(context)
                // Force a check
                newMapper.getNameById(1000000, VillageType.HOME)
                mapper = newMapper
            } catch (t: Throwable) {
                t.printStackTrace()
                errorMsg = "Failed to load: ${t.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF4285F4))
        }
        return
    }

    if (errorMsg != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
        }
        return
    }

    // val parser = remember(mapper) { VillageDataParser(mapper!!) } // Removing local parser dependency for dashboard
    
    var jsonInput by remember { mutableStateOf("") }
    val currentTime by viewModel.currentTime.collectAsState()

    // Local processing of upgrades list for UI mapping
    val parsedUpgrades = repositoryUpgrades.map { item ->
         com.example.cocwidget.data.VillageDataParser.ParsedUpgrade(
            id = item.id,
            dataId = item.dataId,
            name = item.name,
            type = when(item.type) {
                com.example.cocwidget.data.UpgradeType.BUILDING -> "Building"
                com.example.cocwidget.data.UpgradeType.HERO -> "Hero"
                com.example.cocwidget.data.UpgradeType.TROOP -> "Troop"
                com.example.cocwidget.data.UpgradeType.SPELL -> "Spell"
                com.example.cocwidget.data.UpgradeType.PET -> "Pet"
                com.example.cocwidget.data.UpgradeType.SIEGE -> "Siege Machine"
                else -> "Other"
            },
            currentLevel = item.currentLevel,
            targetLevel = item.targetLevel,
            timerSeconds = ((item.durationMinutes * 60) - ((currentTime - item.startTime) / 1000)).toInt().coerceAtLeast(0),
            progress = item.progress,
            villageType = item.village,
            playerTag = item.playerTag,
            playerName = item.playerName
        )
    }


    // Colors
    val backgroundColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF5F5F7)
    val cardBgColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White // Replaced cardColor to avoid conflict if any
    val primaryColor = Color(0xFF4285F4)
    val onPrimaryColor = Color.White
    val mainTextColor = if (isDarkTheme) Color.White else Color(0xFF1A1C1E)
    val subTextColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF757575)

    // JSON Input Dialog
    if (showJsonDialog) {
        Dialog(
            onDismissRequest = { showJsonDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ImportHubScreen(
                currentJson = jsonInput,
                onJsonChange = { jsonInput = it },
                onSync = {
                    try {
                        // parsedUpgrades = parser.parseVillageData(jsonInput) // No longer needed locally
                        viewModel.importJson(jsonInput) // This now replaces data in repository
                        viewModel.saveVillageJson(jsonInput) // Keep raw for reference if needed
                        jsonInput = "" // Clear input after successful sync
                        showJsonDialog = false
                    } catch (e: Exception) { }
                },
                onDismiss = { showJsonDialog = false },
                isDarkTheme = isDarkTheme
            )
        }
    }

    // Main Content
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Dashboard",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = mainTextColor
                        )
                        Text(
                            "Empire Overview",
                            style = MaterialTheme.typography.bodyMedium,
                            color = subTextColor
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            BuilderWidget().updateAll(context)
                            // Optional: Show a toast? 
                        }
                    }) {
                        Icon(
                            Icons.Default.Widgets,
                            contentDescription = "Sync Widget",
                            tint = mainTextColor
                        )
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (isDarkTheme) Icons.Default.Brightness7 else Icons.Default.Brightness4, 
                            contentDescription = "Theme", 
                            tint = mainTextColor
                        )
                    }
                }
            }

            // Sync Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .clickable { 
                            jsonInput = "" // Clear for new sync
                            showJsonDialog = true 
                        },
                    shape = RoundedCornerShape(100.dp), // Pill shape as per design
                    colors = CardDefaults.cardColors(containerColor = primaryColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Sync,
                            contentDescription = null,
                            tint = onPrimaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Sync Village",
                            color = onPrimaryColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Show when last sync was
                        val lastSyncLabel = if (savedJson.isNotEmpty()) "RECENT" else "NEVER"
                        Text(
                            "LAST: $lastSyncLabel >", 
                            color = onPrimaryColor.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Stats Row
            val homeUpgrades = parsedUpgrades.filter { it.villageType == VillageType.HOME }
            val builderUpgrades = parsedUpgrades.filter { it.villageType == VillageType.BUILDER_BASE }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Home,
                        value = homeUpgrades.size.toString(),
                        label = "HOME",
                        iconColor = Color(0xFF4285F4),
                        bgColor = Color(0xFFE8F0FE)
                    )
                    DashboardStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Build,
                        value = builderUpgrades.size.toString(),
                        label = "BUILDER",
                        iconColor = Color(0xFFF9AB00),
                        bgColor = Color(0xFFFFF7E0)
                    )
                    DashboardStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.List,
                        value = parsedUpgrades.size.toString(),
                        label = "TOTAL",
                        iconColor = Color(0xFFAA00FF),
                        bgColor = Color(0xFFF3E5F5)
                    )
                }
            }

            // Active Upgrades Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Active Upgrades",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = mainTextColor
                        )
                    }
                    
                    Surface(
                        color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            "${parsedUpgrades.size} BUSY",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else Color(0xFF616161)
                        )
                    }
                }
            }

            // Upgrades List
            val groupedUpgrades = parsedUpgrades.groupBy { it.playerTag.ifEmpty { "Unknown" } }
            
            groupedUpgrades.forEach { (tag, upgrades) ->
                val playerName = upgrades.firstOrNull()?.playerName?.ifEmpty { "Unknown Player" } ?: "Unknown Player"
                
                // Player Header
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (tag == "Unknown") "Unknown Tag" else tag,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryColor
                        )
                        if (playerName != "Unknown Player" && playerName.isNotEmpty()) {
                             Text(
                                text = playerName,
                                style = MaterialTheme.typography.titleSmall,
                                color = subTextColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Divider(color = if (isDarkTheme) Color(0xFF334155) else Color.LightGray)
                         Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                val playerHomeUpgrades = upgrades.filter { it.villageType == VillageType.HOME }
                val playerBuilderUpgrades = upgrades.filter { it.villageType == VillageType.BUILDER_BASE }

                if (playerHomeUpgrades.isNotEmpty()) {
                     item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                             Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Home Village",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = mainTextColor
                            )
                        }
                    }
                    items(playerHomeUpgrades) { upgrade ->
                        DashboardUpgradeCard(
                            upgrade = upgrade,
                            cardContainerColor = cardBgColor,
                            textColor = mainTextColor,
                            subTextColor = subTextColor,
                            isDarkTheme = isDarkTheme,
                            mapper = mapper
                        )
                    }
                }
                
                if (playerBuilderUpgrades.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                             Icon(
                                Icons.Default.Build,
                                contentDescription = null,
                                tint = Color(0xFFF9AB00),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Builder Base",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = mainTextColor
                            )
                        }
                    }
                    items(playerBuilderUpgrades) { upgrade ->
                        DashboardUpgradeCard(
                            upgrade = upgrade,
                            cardContainerColor = cardBgColor,
                            textColor = mainTextColor,
                            subTextColor = subTextColor,
                            isDarkTheme = isDarkTheme,
                            mapper = mapper
                        )
                    }
                }
            }
            
            if (parsedUpgrades.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(cardBgColor, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                         Text(
                            "No active upgrades",
                            color = subTextColor,
                            style = MaterialTheme.typography.titleMedium
                         )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    iconColor: Color,
    bgColor: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor), // Use the tinted color for the whole card
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), // Flat but colored looks modern
        border = androidx.compose.foundation.BorderStroke(1.dp, iconColor.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White), // White circle behind icon
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Value
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1A1C1E)
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Label
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = iconColor.copy(alpha = 0.8f), // Colored label
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun DashboardUpgradeCard(
    upgrade: ParsedUpgrade,
    cardContainerColor: Color,
    textColor: Color,
    subTextColor: Color,
    isDarkTheme: Boolean,
    mapper: GameDataMapper? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), // Flat in modern/dark
        border = if (isDarkTheme) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)) else null
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header: Icon + Name
            Row(verticalAlignment = Alignment.Top) {
                // Circle Icon Background
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF5F5F7)),
                    contentAlignment = Alignment.Center
                ) {
                   Icon(
                        getIconForType(upgrade.type),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF455A64)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val finalDataId = if (upgrade.dataId == 0) {
                                upgrade.id.split("_").firstOrNull()?.toIntOrNull() ?: 0
                            } else {
                                upgrade.dataId
                            }
                            val displayName = if (upgrade.name.startsWith("Item") || upgrade.name.startsWith("Unknown")) {
                                mapper?.getNameById(finalDataId, upgrade.villageType) ?: upgrade.name
                            } else {
                                upgrade.name
                            }
                            Text(
                                displayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                "ID: $finalDataId",
                                style = MaterialTheme.typography.labelSmall,
                                color = subTextColor
                            )
                        }
                        
                        // Village Type Badge
                        Surface(
                            color = if (upgrade.villageType == VillageType.HOME) 
                                (if (isDarkTheme) Color(0xFF1E3A8A) else Color(0xFFE3F2FD)) 
                            else 
                                (if (isDarkTheme) Color(0xFF422006) else Color(0xFFFFF8E1)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = if (upgrade.villageType == VillageType.HOME) "HOME" else "BUILDER",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (upgrade.villageType == VillageType.HOME) 
                                    (if (isDarkTheme) Color(0xFF93C5FD) else Color(0xFF1976D2))
                                else 
                                    (if (isDarkTheme) Color(0xFFFDE047) else Color(0xFFFBC02D))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Level ${upgrade.currentLevel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            Icons.Default.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp).padding(horizontal = 4.dp),
                            tint = subTextColor
                        )
                        Text(
                            "${upgrade.targetLevel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Time Stats
            Row(
                 modifier = Modifier.fillMaxWidth(),
                 horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "TIME REMAINING",
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        upgrade.remainingTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "COMPLETES ${upgrade.completionTimeFormatted.uppercase().take(6)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}


fun getIconForType(type: String): ImageVector {
    return when (type) {
        "Building" -> Icons.Default.Home
        "Troop" -> Icons.Default.Person
        "Hero" -> Icons.Default.Star
        "Spell" -> Icons.Default.AutoFixHigh
        "Pet" -> Icons.Default.Pets
        "Siege Machine" -> Icons.Default.DirectionsCar
        else -> Icons.Default.QuestionMark
    }
}
