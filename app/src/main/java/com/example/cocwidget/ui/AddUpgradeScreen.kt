package com.example.cocwidget.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeType
import com.example.cocwidget.data.VillageType
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddUpgradeScreen(
    onAddUpgrade: (UpgradeItem) -> Unit,
    onImportJson: (String) -> Unit,
    buildings: List<com.example.cocwidget.data.BuildingData> = emptyList(),
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(UpgradeType.BUILDING) }
    var currentLevel by remember { mutableStateOf("1") }
    var targetLevel by remember { mutableStateOf("2") }
    // Duration inputs
    var durationDays by remember { mutableStateOf("0") }
    var durationHours by remember { mutableStateOf("0") }
    var durationMinutes by remember { mutableStateOf("0") }
    
    var village by remember { mutableStateOf(VillageType.HOME) }
    var resource by remember { mutableStateOf<String?>(null) }
    var imageUrl by remember { mutableStateOf<String?>(null) }

    // Dropdown state
    var expanded by remember { mutableStateOf(false) }
    val filteredBuildings = buildings.filter { 
        it.village?.lowercase() == (if (village == VillageType.HOME) "home" else "builderbase") 
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Upgrade") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        var showJsonInput by remember { mutableStateOf(false) }
        var jsonInput by remember { mutableStateOf("") }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            
            Button(
                onClick = { showJsonInput = !showJsonInput },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showJsonInput) "Hide JSON Import" else "Import from Player JSON")
            }

            if (showJsonInput) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste JSON Here") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 8
                )
                Button(
                    onClick = {
                        if (jsonInput.isNotBlank()) {
                            onImportJson(jsonInput)
                            onBack()
                        }
                    }, 
                    enabled = jsonInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Text("Import Data")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            }

            // Village inputs - Moved up because it filters buildings
            Text("Village", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                VillageType.values().forEach { v ->
                    FilterChip(
                        selected = village == v,
                        onClick = { 
                            village = v
                            // Reset name when village changes as it filters buildings
                            name = ""
                            resource = null
                        },
                        label = { Text(v.name.replace("_", " ")) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Building Selection Dropdown
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Building Name") },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                )
                
                if (filteredBuildings.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        filteredBuildings.forEach { building ->
                            DropdownMenuItem(
                                text = { Text(building.name) },
                                onClick = {
                                    name = building.name
                                    type = UpgradeType.BUILDING
                                    resource = building.upgrade_resource
                                    imageUrl = building.levelImages?.get(targetLevel) ?: building.imageUrl
                                    expanded = false
                                    
                                    // Auto-fill levels if available
                                    building.levels?.firstOrNull()?.let {
                                        targetLevel = it.level.toString()
                                        currentLevel = (it.level - 1).coerceAtLeast(0).toString()
                                        
                                        // Auto-fill duration
                                        val totalSeconds = it.build_time ?: 0
                                        durationDays = (totalSeconds / 86400).toString()
                                        durationHours = ((totalSeconds % 86400) / 3600).toString()
                                        durationMinutes = ((totalSeconds % 3600) / 60).toString()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Sync targets when levels change
            LaunchedEffect(name, targetLevel) {
                if (name.isNotBlank()) {
                    val building = buildings.find { it.name == name }
                    resource = building?.upgrade_resource
                    imageUrl = building?.levelImages?.get(targetLevel) ?: building?.imageUrl
                    val levelData = building?.levels?.find { it.level.toString() == targetLevel }
                    levelData?.let {
                        val totalSeconds = it.build_time ?: 0
                        durationDays = (totalSeconds / 86400).toString()
                        durationHours = ((totalSeconds % 86400) / 3600).toString()
                        durationMinutes = ((totalSeconds % 3600) / 60).toString()
                    }
                }
            }
            
            if (resource != null) {
                Text(
                    text = "Resource: $resource",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            imageUrl?.let { url ->
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = url,
                    contentDescription = "Building Image",
                    modifier = Modifier
                        .height(100.dp)
                        .fillMaxWidth()
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Type inputs
            Text("Category", style = MaterialTheme.typography.titleMedium)
            ScrollableTypeSelector(
                selectedType = type,
                onTypeSelected = { type = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Level inputs
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = currentLevel,
                    onValueChange = { if (it.all { char -> char.isDigit() }) currentLevel = it },
                    label = { Text("Current Lvl") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = targetLevel,
                    onValueChange = { 
                        if (it.all { char -> char.isDigit() }) {
                            targetLevel = it
                            currentLevel = (it.toIntOrNull()?.minus(1)?.coerceAtLeast(0) ?: 0).toString()
                        }
                    },
                    label = { Text("Target Lvl") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Duration Inputs
            Text("Duration", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = durationDays,
                    onValueChange = { if (it.all { char -> char.isDigit() }) durationDays = it },
                    label = { Text("Days") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = durationHours,
                    onValueChange = { if (it.all { char -> char.isDigit() }) durationHours = it },
                    label = { Text("Hours") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = durationMinutes,
                    onValueChange = { if (it.all { char -> char.isDigit() }) durationMinutes = it },
                    label = { Text("Mins") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    val days = durationDays.toLongOrNull() ?: 0
                    val hours = durationHours.toLongOrNull() ?: 0
                    val mins = durationMinutes.toLongOrNull() ?: 0
                    
                    val totalMinutes = (days * 24 * 60) + (hours * 60) + mins
                    val totalSeconds = (days * 86400) + (hours * 3600) + (mins * 60)
                    
                    if (name.isNotBlank() && totalSeconds > 0) {
                        val upgrade = UpgradeItem(
                            name = name,
                            type = type,
                            currentLevel = currentLevel.toIntOrNull() ?: 0,
                            targetLevel = targetLevel.toIntOrNull() ?: 0,
                            startTime = System.currentTimeMillis(),
                            durationMinutes = totalMinutes,
                            village = village,
                            resource = resource,
                            imageUrl = imageUrl,
                            totalSeconds = totalSeconds
                        )
                        onAddUpgrade(upgrade)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && 
                        ((durationDays.toLongOrNull() ?: 0) + 
                         (durationHours.toLongOrNull() ?: 0) + 
                         (durationMinutes.toLongOrNull() ?: 0)) > 0
            ) {
                Text("Start Upgrade")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrollableTypeSelector(
    selectedType: UpgradeType,
    onTypeSelected: (UpgradeType) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(UpgradeType.values().size) { index ->
            val type = UpgradeType.values()[index]
            FilterChip(
                selected = selectedType == type,
                onClick = { onTypeSelected(type) },
                label = { Text(type.name) }
            )
        }
    }
}
