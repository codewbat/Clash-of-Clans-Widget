package com.example.cocwidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cocwidget.data.UpgradeCategory
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.VillageType
import com.example.cocwidget.data.category
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.cocwidget.widget.getIconResourceForType
import androidx.compose.ui.res.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Re-applying the ViewModel flow collection since the previous attempt failed due to partial file reading context or tool misuse
fun MainScreen(
    viewModel: BuilderViewModel,
    onAddClick: () -> Unit
) {
    val upgrades by viewModel.upgrades.collectAsState()
    val currentTime by viewModel.currentTime.collectAsState()
    val homeBuilderCount by viewModel.homeBuilderCount.collectAsState()
    val builderBaseBuilderCount by viewModel.builderBaseBuilderCount.collectAsState()

    var showEditHomeBuilders by remember { mutableStateOf(false) }
    var showEditBuilderBaseBuilders by remember { mutableStateOf(false) }

    if (showEditHomeBuilders) {
        EditBuilderCountDialog(
            currentCount = homeBuilderCount,
            onConfirm = { 
                viewModel.updateHomeBuilderCount(it)
                showEditHomeBuilders = false
            },
            onDismiss = { showEditHomeBuilders = false }
        )
    }
    
    if (showEditBuilderBaseBuilders) {
        EditBuilderCountDialog(
            currentCount = builderBaseBuilderCount,
            onConfirm = { 
                viewModel.updateBuilderBaseBuilderCount(it)
                showEditBuilderBaseBuilders = false
            },
            onDismiss = { showEditBuilderBaseBuilders = false }
        )
    }

    val activeUpgrades = remember(upgrades, currentTime) {
        upgrades.filter { !it.isCompleted }.sortedBy { it.endTime }
    }
    
    val completedUpgrades = remember(upgrades) {
        upgrades.filter { it.isCompleted }.sortedByDescending { it.endTime }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Apprentice Builder") },
                actions = {
                    IconButton(onClick = onAddClick) {
                        Icon(Icons.Default.Add, contentDescription = "Add Upgrade")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        // Home Builders: Home Village + Builder Category
        val homeBuilderUpgrades = activeUpgrades.filter {
            it.village == VillageType.HOME && it.type.category == UpgradeCategory.BUILDER
        }

        // Builder Base: Builder Base (Everything usually uses the Master Builder/Copter, technically Lab exists but often tracked together or separate? User asked for separate builder base builder)
        // Let's separate Builder Base Builder vs Builder Base Lab if needed. User said "Lab update" implies Home Lab? Or All Labs?
        // Let's split all Lab updates into a "Laboratory" section, distinguishing Home/Builder inside it?
        // Or keep Builder Base Lab in Builder Base?
        // Logic:
        // 1. Home Builders (Home & Builder)
        // 2. Builder Base (All Builder Base? - Verify if Builder Base has distinct research timer? Yes "Star Laboratory". It runs parallel to Master Builder.)
        // User asked for "separate card for home builder and builder base builder".
        // And "for lab update".
        // I will make 3 distinctive groups:
        // A. Home Builders
        // B. Builder Base Builders
        // C. Laboratory (Home + Builder Base Research)

        val builderBaseBuilderUpgrades = activeUpgrades.filter {
            it.village == VillageType.BUILDER_BASE && it.type.category == UpgradeCategory.BUILDER
        }

        val labUpgrades = activeUpgrades.filter {
            it.type.category == UpgradeCategory.LAB
        }

        val petUpgrades = activeUpgrades.filter {
            it.type.category == UpgradeCategory.PET
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Home Village Builders
            item {
                VillageHeader(
                    title = "Home Village Builders",
                    icon = Icons.Default.Home,
                    activeCount = homeBuilderUpgrades.size,
                    totalBuilders = homeBuilderCount, // Dynamic
                    onEditClick = { showEditHomeBuilders = true }
                )
            }

            if (homeBuilderUpgrades.isNotEmpty()) {
                items(homeBuilderUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            } else {
                 item { NoUpgradesText() }
            }

            // 2. Pet House (Home Village)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                VillageHeader(
                    title = "Pet House",
                    icon = Icons.Default.Face,
                    activeCount = petUpgrades.size,
                    totalBuilders = 1 // Pet House MAX
                    // Correction: Pet House upgrades *pets* one at a time. Total slots = 1.
                    // But maybe user meant "Pet House" as in "Pets assigned"?
                    // For upgrading, it's 1 at a time per Pet House.
                    // Let's keep 4 as max pets or 1 as upgrade slot?
                    // Pets can be upgraded 1 at a time. The limit is the Pet House level
                    // which unlocks slots, but upgrades are sequential?
                    // Actually, you can upgrade 1 pet at a time. So totalBuilders = 1 is correct for "upgrading".
                    // Unless multiple pets can upgrade? No, "The Pet House ... allows you to upgrade your Hero Pets one at a time."
                )
            }

            if (petUpgrades.isNotEmpty()) {
                items(petUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            } else {
                 item { NoUpgradesText() }
            }

            // 3. Builder Base Builders
            item {
                Spacer(modifier = Modifier.height(8.dp))
                VillageHeader(
                    title = "Builder Base",
                    icon = Icons.Default.Build,
                    activeCount = builderBaseBuilderUpgrades.size,
                    totalBuilders = builderBaseBuilderCount, // Dynamic
                    onEditClick = { showEditBuilderBaseBuilders = true }
                )
            }

            if (builderBaseBuilderUpgrades.isNotEmpty()) {
                items(builderBaseBuilderUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            } else {
                 item { NoUpgradesText() }
            }
            
            // 3. Laboratory
             item {
                Spacer(modifier = Modifier.height(8.dp))
                // Use a potion icon or science icon. Using CheckCircle as placeholder or generic.
                // Assuming Lab has 1 slot usually per village.
                VillageHeader(
                    title = "Laboratory",
                    icon = Icons.Default.Star, // Star for Lab? or generic
                    activeCount = labUpgrades.size,
                    totalBuilders = 2 // 1 Home + 1 Builder Base max
                )
            }

            if (labUpgrades.isNotEmpty()) {
                items(labUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            } else {
                 item { NoUpgradesText() }
            }

            // 5. Helpers & Assistants
            val helperUpgrades = activeUpgrades.filter {
                it.type.category == UpgradeCategory.HELPER
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                VillageHeader(
                    title = "Helpers & Assistants",
                    icon = Icons.Default.Person,
                    activeCount = helperUpgrades.size,
                    totalBuilders = 3 // Assuming 3 helpers for now based on JSON
                )
            }

            if (helperUpgrades.isNotEmpty()) {
                items(helperUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            } else {
                 item { NoUpgradesText() }
            }

            if (completedUpgrades.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                    Text(
                        "Completed",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(completedUpgrades, key = { it.id }) { upgrade ->
                    UpgradeCard(
                        upgrade = upgrade,
                        currentTime = currentTime,
                        onDelete = { viewModel.removeUpgrade(it) }
                    )
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun VillageHeader(
    title: String,
    icon: ImageVector,
    activeCount: Int,
    totalBuilders: Int,
    onEditClick: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                 Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                 Text(
                    "Builders: $activeCount / $totalBuilders",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            if (onEditClick != null) {
                IconButton(onClick = onEditClick) {
                    Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit")
                }
            }
        }
    }
}

@Composable
fun EditBuilderCountDialog(
    currentCount: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var count by remember { mutableIntStateOf(currentCount) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Builder Count") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledIconButton(onClick = { if (count > 1) count-- }) {
                        Text("-", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    FilledIconButton(onClick = { if (count < 10) count++ }) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(count) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


@Composable
fun NoUpgradesText() {
    Text(
        "No active upgrades",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun StatsRow(activeCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatItem(
            label = "Builders Busy",
            value = "$activeCount / 6", // Assuming 6 builders max usually
            icon = Icons.Default.Person,
            maxwidth = 0.5f
        )
        StatItem(
            label = "Free",
            value = (6 - activeCount).coerceAtLeast(0).toString(),
            icon = Icons.Default.Build
        )
    }
}

@Composable
fun StatItem(label: String, value: String, icon: ImageVector , maxwidth : Float = 1f) {
    Card(
        modifier = Modifier.fillMaxWidth(fraction = maxwidth),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun UpgradeCard(
    upgrade: UpgradeItem,
    currentTime: Long,
    onDelete: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Entity Image
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (upgrade.imageUrl != null) {
                        AsyncImage(
                            model = upgrade.imageUrl,
                            contentDescription = upgrade.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp),
                            error = painterResource(getIconResourceForType(upgrade.type)),
                            placeholder = painterResource(getIconResourceForType(upgrade.type))
                        )
                    } else {
                        Icon(
                            painter = painterResource(getIconResourceForType(upgrade.type)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                upgrade.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Lvl ${upgrade.currentLevel} -> ${upgrade.targetLevel}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { onDelete(upgrade.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${(upgrade.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    
                    LinearProgressIndicator(
                        progress = { upgrade.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            Text(
                if (upgrade.village == VillageType.HOME) "Home Village" else "Builder Base",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!upgrade.isCompleted) {
                val progress = upgrade.progress
                val timeRemaining = upgrade.endTime - currentTime
                
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        formatDuration(timeRemaining),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Upgrade Complete!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

fun formatDuration(millis: Long): String {
    if (millis <= 0) return "0s"
    val seconds = millis / 1000
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    
    return buildString {
        if (days > 0) append("${days}d ")
        if (hours > 0) append("${hours}h ")
        if (minutes > 0 || (days == 0L && hours == 0L)) append("${minutes}m")
    }.trim()
}
