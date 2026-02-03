package com.example.cocwidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun UpgradeTrackerScreen(viewModel: com.example.cocwidget.ui.BuilderViewModel) {
    val context = LocalContext.current
    var mapper by remember { mutableStateOf<GameDataMapper?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    
    // Persistence
    val savedJson by viewModel.villageJson.collectAsState()
    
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

    val parser = remember(mapper) { VillageDataParser(mapper!!) }
    
    var jsonInput by remember { mutableStateOf("") }
    // Initialize jsonInput from savedJson
    LaunchedEffect(savedJson) {
        if (jsonInput.isBlank() && savedJson.isNotBlank()) {
            jsonInput = savedJson
        }
    }
    
    var parsedUpgrades by remember { mutableStateOf<List<ParsedUpgrade>>(emptyList()) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Auto-parse
    LaunchedEffect(jsonInput, mapper) {
        if (mapper != null && jsonInput.isNotBlank()) {
             try {
                parsedUpgrades = parser.parseVillageData(jsonInput)
            } catch (e: Exception) { /* Ignore */ }
        }
    }
    
    // Timer
    LaunchedEffect(key1 = true) {
        while (true) {
            delay(1000)
            currentTime = System.currentTimeMillis()
        }
    }

    // Colors
    val backgroundColor = Color(0xFFF5F5F7)
    val cardColor = Color.White
    val primaryColor = Color(0xFF4285F4)
    val onPrimaryColor = Color.White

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
                        parsedUpgrades = parser.parseVillageData(jsonInput)
                        viewModel.saveVillageJson(jsonInput)
                        showJsonDialog = false
                    } catch (e: Exception) { }
                },
                onDismiss = { showJsonDialog = false }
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
                            color = Color(0xFF1A1C1E)
                        )
                        Text(
                            "Empire Overview",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF757575)
                        )
                    }
                    IconButton(onClick = { /* Settings? */ }) {
                        Icon(Icons.Default.DarkMode, contentDescription = "Theme", tint = Color(0xFF1A1C1E))
                    }
                }
            }

            // Sync Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .clickable { showJsonDialog = true },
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
                        Text(
                            "LAST: JUST NOW >", // Could make this dynamic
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Active Upgrades",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1C1E)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        color = Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            "${parsedUpgrades.size} BUSY",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF616161)
                        )
                    }
                }
            }

            // Upgrades List
            if (homeUpgrades.isNotEmpty()) {
                items(homeUpgrades) { upgrade ->
                    DashboardUpgradeCard(upgrade)
                }
            }
            
            if (builderUpgrades.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                         Icon(
                            Icons.Default.Build,
                            contentDescription = null,
                            tint = Color(0xFFF9AB00),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Builder Base",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1C1E)
                        )
                        // Simple line separator
                        Spacer(modifier = Modifier.width(16.dp))
                        Divider(modifier = Modifier.weight(1f), color = Color.LightGray)
                    }
                     Spacer(modifier = Modifier.height(16.dp))
                }
                items(builderUpgrades) { upgrade ->
                    DashboardUpgradeCard(upgrade)
                }
            }
            
            if (parsedUpgrades.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color.White, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                         Text(
                            "No active upgrades",
                            color = Color.Gray,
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp), // Softer corners
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp) // Slight lift
    ) {
        Column(
            modifier = Modifier.padding(vertical = 24.dp), // Taller card
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1C1E)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFAAAAAA),
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun DashboardUpgradeCard(upgrade: ParsedUpgrade) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header: Icon + Name
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Circle Icon Background
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5F5F7)), // Light gray
                    contentAlignment = Alignment.Center
                ) {
                   Icon(
                        getIconForType(upgrade.type),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color(0xFF455A64)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        "${upgrade.name} (${upgrade.dataId})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1C1E)
                    )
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
                            tint = Color(0xFFBDBDBD)
                        )
                        Text(
                            "${upgrade.targetLevel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                
                Text(
                     if (upgrade.villageType == VillageType.HOME) "HOME" else "BUILDER",
                     style = MaterialTheme.typography.labelSmall,
                     color = Color(0xFFBDBDBD),
                     fontWeight = FontWeight.Bold,
                     letterSpacing = 1.sp
                )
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
                        color = Color(0xFFAAAAAA),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        upgrade.remainingTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1C1E)
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "COMPLETES ${upgrade.completionTimeFormatted.uppercase().take(6)}", // e.g. FEB 11
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFAAAAAA),
                        fontWeight = FontWeight.Bold
                    )
                     Spacer(modifier = Modifier.height(4.dp))
                     
                     val progressInt = (upgrade.progress * 100).toInt()
                     Text(
                        "$progressInt%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00C853)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Progress Bar
            LinearProgressIndicator(
                progress = { upgrade.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF00Bfa5),
                trackColor = Color(0xFFEEEEEE),
            )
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
