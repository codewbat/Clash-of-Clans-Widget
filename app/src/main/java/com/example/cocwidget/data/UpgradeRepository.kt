package com.example.cocwidget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.long
import kotlinx.serialization.json.JsonObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.EntryPointAccessors

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "upgrades")



@Singleton
class UpgradeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetManagerProvider: javax.inject.Provider<com.example.cocwidget.service.WidgetManager>
) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RepositoryEntryPoint {
        fun upgradeRepository(): UpgradeRepository
    }

    private val upgradesKey = stringPreferencesKey("upgrade_list")
    private val homeBuilderCountKey = androidx.datastore.preferences.core.intPreferencesKey("home_builder_count")
    private val builderBaseBuilderCountKey = androidx.datastore.preferences.core.intPreferencesKey("builder_base_builder_count")
    private val villageJsonKey = stringPreferencesKey("village_json_raw")
    private val lastWidgetUpdateKey = androidx.datastore.preferences.core.longPreferencesKey("last_widget_update")

    val upgrades: Flow<List<UpgradeItem>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[upgradesKey] ?: "[]"
        try {
            Json.decodeFromString<List<UpgradeItem>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    val homeBuilderCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[homeBuilderCountKey] ?: 5
    }

    val builderBaseBuilderCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[builderBaseBuilderCountKey] ?: 1
    }

    val villageJson: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[villageJsonKey] ?: ""
    }

    val lastWidgetUpdateTime: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[lastWidgetUpdateKey] ?: 0L
    }

    suspend fun addUpgrade(upgrade: UpgradeItem) {
        context.dataStore.edit { preferences ->
            val currentList = try {
                val jsonString = preferences[upgradesKey] ?: "[]"
                Json.decodeFromString<List<UpgradeItem>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
            val newList = currentList + upgrade
            preferences[upgradesKey] = Json.encodeToString(newList)
        }
        widgetManagerProvider.get().updateWidget(immediate = true)
    }

    suspend fun removeUpgrade(id: String) {
        context.dataStore.edit { preferences ->
            val currentList = try {
                val jsonString = preferences[upgradesKey] ?: "[]"
                Json.decodeFromString<List<UpgradeItem>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
            val newList = currentList.filter { it.id != id }
            preferences[upgradesKey] = Json.encodeToString(newList)
        }
        widgetManagerProvider.get().updateWidget(immediate = true)
    }

    suspend fun updateHomeBuilderCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[homeBuilderCountKey] = count
        }
    }

    suspend fun updateBuilderBaseBuilderCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[builderBaseBuilderCountKey] = count
        }
    }

    suspend fun saveVillageJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[villageJsonKey] = json
        }
    }

    suspend fun updateLastWidgetUpdateTime(time: Long) {
        context.dataStore.edit { preferences ->
            preferences[lastWidgetUpdateKey] = time
        }
    }

    suspend fun importJson(json: String) {
        android.util.Log.d("UpgradeRepository", "Importing JSON: $json")
        val jsonParser = Json { ignoreUnknownKeys = true }
        val response = try {
            jsonParser.decodeFromString<CocResponse>(json)
        } catch (e: Exception) {
            android.util.Log.e("UpgradeRepository", "Error parsing JSON", e)
            e.printStackTrace()
            return
        }
        android.util.Log.d("UpgradeRepository", "Parsed Response: $response")

        val mapper = GameDataMapper(context)
        val currentTag = response.tag ?: "Unknown"
        val currentName = response.name ?: "Unknown Player"
        
        // 1. Load ALL existing upgrades
        val allExistingUpgrades = upgrades.first()
        
        // 2. Filter out upgrades stored for THIS player tag (we are about to replace them)
        // Keep upgrades from OTHER players
        val otherPlayerUpgrades = allExistingUpgrades.filter { it.playerTag != currentTag && it.playerTag.isNotEmpty() }
        
        // 3. Prepare to map existing upgrades for THIS player (to preserve startTime if IDs match)
        val existingUpgradesForThisPlayer = allExistingUpgrades
            .filter { it.playerTag == currentTag || (it.playerTag.isEmpty() && currentTag == "Unknown") } // Backward compat
            .associateBy { "${it.village}_${it.type}_${it.dataId}_${it.targetLevel}" }

        val newUpgrades = mutableListOf<UpgradeItem>()
        val jsonTimestamp = response.timestamp ?: (System.currentTimeMillis() / 1000)
        val currentMillis = System.currentTimeMillis()
        val elapsedSecondsSinceExport = (currentMillis / 1000) - jsonTimestamp

        fun JsonElement?.asInt(): Int {
            if (this == null) return 0
            return try {
                val primitive = this.jsonPrimitive
                if (primitive.isString) {
                    primitive.content.toIntOrNull() ?: 0
                } else {
                    primitive.intOrNull ?: primitive.int
                }
            } catch (e: Exception) { 0 }
        }

        fun JsonElement?.asLong(): Long {
            if (this == null) return 0L
            return try {
                val primitive = this.jsonPrimitive
                if (primitive.isString) {
                    primitive.content.toLongOrNull() ?: 0L
                } else {
                    primitive.longOrNull ?: primitive.long
                }
            } catch (e: Exception) { 0L }
        }

        fun processItems(items: List<CocItem>?, type: UpgradeType, village: VillageType) {
            items?.forEach { item ->
                var timerValue = item.timer.asLong()
                
                // Adjust for time passed since JSON was exported
                if (timerValue > 0) {
                    timerValue = (timerValue - elapsedSecondsSinceExport).coerceAtLeast(0L)
                }

                if (timerValue > 0) {
                    val finalDataId = if (item.data.asInt() == 0) item.id.asInt() else item.data.asInt()
                    val targetLevel = item.lvl.asInt() + 1
                    
                    // SPECIAL CASE: Gearing up in Home Village uses the Master Builder (Builder Base)
                    val isGearingUp = item.gear_up.asInt() > 0
                    val finalVillage = if (isGearingUp) VillageType.BUILDER_BASE else village
                    
                    val matchKey = "${finalVillage}_${type}_${finalDataId}_${targetLevel}"
                    val existing = existingUpgradesForThisPlayer[matchKey]
                    
                    val startTimeToUse = existing?.startTime ?: currentMillis
                    val durationMinutesToUse = existing?.durationMinutes ?: (timerValue / 60)
                    
                    var entityName = mapper.getNameById(finalDataId, village)
                    if (entityName.startsWith("Unknown Entity")) {
                        val baseName = when(type) {
                            UpgradeType.BUILDING -> "Building"
                            UpgradeType.HERO -> "Hero"
                            UpgradeType.EQUIPMENT -> "Equipment"
                            UpgradeType.PET -> "Pet"
                            UpgradeType.TROOP -> "Troop"
                            UpgradeType.SPELL -> "Spell"
                            UpgradeType.SIEGE -> "Siege Machine"
                            else -> "Item"
                        }
                        entityName = if (finalDataId > 0) "$baseName ($finalDataId)" else baseName
                    }

                    newUpgrades.add(
                        UpgradeItem(
                            id = existing?.id ?: (finalDataId.toString() + "_" + UUID.randomUUID().toString()),
                            dataId = finalDataId,
                            name = entityName, 
                            type = type,
                            currentLevel = item.lvl.asInt(),
                            targetLevel = targetLevel,
                            startTime = startTimeToUse,
                            durationMinutes = durationMinutesToUse,
                            village = finalVillage,
                            playerTag = currentTag,
                            playerName = currentName
                        )
                    )
                }
            }
        }

        // Home Village
        processItems(response.buildings, UpgradeType.BUILDING, VillageType.HOME)
        processItems(response.heroes, UpgradeType.HERO, VillageType.HOME)
        processItems(response.spells, UpgradeType.SPELL, VillageType.HOME)
        processItems(response.pets, UpgradeType.PET, VillageType.HOME)
        processItems(response.siege_machines, UpgradeType.SIEGE, VillageType.HOME)
        processItems(response.equipment, UpgradeType.EQUIPMENT, VillageType.HOME)
        processItems(response.units, UpgradeType.TROOP, VillageType.HOME)
        processItems(response.traps, UpgradeType.TRAP, VillageType.HOME)

        // Builder Base
        processItems(response.buildings2, UpgradeType.BUILDING, VillageType.BUILDER_BASE)
        processItems(response.heroes2, UpgradeType.HERO, VillageType.BUILDER_BASE)
        processItems(response.units2, UpgradeType.TROOP, VillageType.BUILDER_BASE)
        processItems(response.traps2, UpgradeType.TRAP, VillageType.BUILDER_BASE)

        // MERGE: Combine upgrades from other players with the new list for this player
        val combinedUpgrades = otherPlayerUpgrades + newUpgrades
        
        context.dataStore.edit { preferences ->
            preferences[upgradesKey] = Json.encodeToString(combinedUpgrades)
            preferences[villageJsonKey] = json
        }
        android.util.Log.d("UpgradeRepository", "Import complete. Preserved ${otherPlayerUpgrades.size} other items. Added ${newUpgrades.size} new items. Total: ${combinedUpgrades.size}")
        widgetManagerProvider.get().updateWidget(immediate = true)
    }
}
