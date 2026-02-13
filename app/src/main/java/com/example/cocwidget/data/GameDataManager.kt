package com.example.cocwidget.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.InputStream
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

class GameDataManager(private val context: Context) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface GameDataManagerEntryPoint {
        fun gameDataManager(): GameDataManager
    }
    private val json = Json { ignoreUnknownKeys = true }
    private var gameMetadata: GameMetadata? = null
    private var idToEntityMap: Map<Int, BuildingData> = emptyMap()

    @Serializable
    private data class DetailedAssetInfo(
        val name: String? = null,
        val levels: Map<String, String>? = null,
        val icon: String? = null,
        val character: String? = null
    )

    init {
        loadData()
    }

    private fun loadData() {
        try {
            val jsonString = context.assets.open("buildings.json").bufferedReader().use { it.readText() }
            val metadata = json.decodeFromString<GameMetadata>(jsonString)
            gameMetadata = metadata

            val imageMappingJson = context.assets.open("entity_images.json").bufferedReader().use { it.readText() }
            val imageMap = try {
                json.decodeFromString<Map<String, String>>(imageMappingJson)
            } catch (e: Exception) {
                android.util.Log.e("GameDataManager", "Error parsing entity_images.json", e)
                emptyMap<String, String>()
            }

            val detailedImageMappingJson = try {
            context.assets.open("detailed_entity_images.json").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            android.util.Log.e("GameDataManager", "detailed_entity_images.json not found", e)
            null
        }

        val detailedImageMap = if (detailedImageMappingJson != null) {
            try {
                json.decodeFromString<Map<String, Map<String, DetailedAssetInfo>>>(detailedImageMappingJson)
            } catch (e: Exception) {
                android.util.Log.e("GameDataManager", "Error parsing detailed_entity_images.json", e)
                null
            }
        } else null

        val baseUrl = "https://assets.clashk.ing"

        // Consolidate all entities into a single map for quick ID lookup
        val allEntities = mutableListOf<BuildingData>()
        allEntities.addAll(metadata.buildings)
        allEntities.addAll(metadata.traps)
        allEntities.addAll(metadata.troops)
        allEntities.addAll(metadata.heroes)
        allEntities.addAll(metadata.spells)
        allEntities.addAll(metadata.equipment)
        allEntities.addAll(metadata.pets)
        allEntities.addAll(metadata.helpers)
        
        idToEntityMap = allEntities.associateBy { it._id }.mapValues { entry ->
            var entity = entry.value
            
            // 1. Try to find level-specific images in detailed map
            val detailedEntry = detailedImageMap?.values?.firstNotNullOfOrNull { 
                it[entity._id.toString()] ?: it[entity.name]
            }
            if (detailedEntry != null) {
                val levelImages = detailedEntry.levels?.mapValues { (_, path) ->
                    if (path.startsWith("/")) "$baseUrl$path" else path
                }
                if (levelImages != null) {
                    entity = entity.copy(levelImages = levelImages)
                }

                // Use icon or character as main image if available
                val baseImage = detailedEntry.icon ?: detailedEntry.character
                if (baseImage != null) {
                    val finalPath = if (baseImage.startsWith("/")) "$baseUrl$baseImage" else baseImage
                    entity = entity.copy(imageUrl = finalPath)
                }
            }

            // 2. Fallback to generic image from entity_images.json if not already set or as a secondary option
            val imageUrl = imageMap[entity.name]
            if (entity.imageUrl == null && imageUrl != null) {
                entity = entity.copy(imageUrl = imageUrl)
            }
            
            entity
        }
        
        android.util.Log.d("GameDataManager", "Loaded ${idToEntityMap.size} entities with ${imageMap.size} generic and ${detailedImageMap?.size ?: 0} categories of detailed mappings.")
        
        // Log a few sample entities with their image URLs for debugging
        idToEntityMap.entries.take(5).forEach { (id, entity) ->
            android.util.Log.d("GameDataManager", "Sample entity: id=$id, name=${entity.name}, imageUrl=${entity.imageUrl}, levelImageCount=${entity.levelImages?.size}")
        }
        } catch (e: Exception) {
            android.util.Log.e("GameDataManager", "Error loading buildings.json", e)
        }
    }

    fun getAllBuildings(): List<BuildingData> {
        return gameMetadata?.buildings ?: emptyList()
    }

    fun getEntityById(id: Int): BuildingData? {
        val entity = idToEntityMap[id]
        android.util.Log.d("GameDataManager", "getEntityById($id): name=${entity?.name}, imageUrl=${entity?.imageUrl}, levelImages=${entity?.levelImages?.keys}")
        return entity
    }

    fun getEntityByName(name: String): BuildingData? {
        return idToEntityMap.values.find { it.name.equals(name, ignoreCase = true) }
    }

    fun getNameById(id: Int): String {
        return getEntityById(id)?.name ?: "Unknown Entity ($id)"
    }

    fun getUpgradeTime(name: String, targetLevel: Int): Int {
        val entity = getEntityByName(name) ?: return 0
        val levelData = entity.levels?.find { it.level == targetLevel }
        return levelData?.build_time ?: levelData?.upgrade_time ?: 0
    }

    fun getUpgradeTimeById(id: Int, targetLevel: Int): Int {
        val entity = getEntityById(id) ?: return 0
        val levelData = entity.levels?.find { it.level == targetLevel }
        return levelData?.build_time ?: levelData?.upgrade_time ?: 0
    }
}
