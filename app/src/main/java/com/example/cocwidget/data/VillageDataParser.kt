package com.example.cocwidget.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.*

class VillageDataParser(private val gameDataManager: GameDataManager) {
    
    data class ParsedUpgrade(
        val id: String,
        val dataId: Int,
        val name: String,
        val type: String,
        val currentLevel: Int,
        val targetLevel: Int,
        val timerSeconds: Int,
        val progress: Float, // Pass explicit progress
        val villageType: VillageType,
        val isUsingBuilderPotion: Boolean = false,
        val isGearUp: Boolean = false,
        val isSupercharge: Boolean = false,
        val playerTag: String = "",
        val playerName: String = "",
        val resource: String? = null,
        val imageUrl: String? = null
    ) {
        val remainingTime: String
            get() = formatSeconds(timerSeconds)
        
        val completionTime: Date
            get() {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.SECOND, timerSeconds)
                return calendar.time
            }
        
        val completionTimeFormatted: String
            get() = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(completionTime)
    }
    
    fun parseVillageData(jsonString: String): List<ParsedUpgrade> {
        val upgrades = mutableListOf<ParsedUpgrade>()
        try {
            val jsonElement = JsonParser.parseString(jsonString)
            if (!jsonElement.isJsonObject) return emptyList()
            
            val jsonObject = jsonElement.asJsonObject
            
            // Parse Home Village buildings
            parseBuildingsArray(jsonObject, "buildings", VillageType.HOME, upgrades)
            
            // Parse Builder Base buildings
            parseBuildingsArray(jsonObject, "buildings2", VillageType.BUILDER_BASE, upgrades)
            
            // Parse Pets
            parsePetsArray(jsonObject, upgrades)
            
            // Parse Siege Machines
            parseSiegeArray(jsonObject, upgrades)
            
            // Parse Helpers
            parseHelpersArray(jsonObject, upgrades)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return upgrades
    }
    
    private fun parseBuildingsArray(
        jsonObject: JsonObject,
        arrayName: String,
        villageType: VillageType,
        upgrades: MutableList<ParsedUpgrade>
    ) {
        if (!jsonObject.has(arrayName)) return
        val buildingsArray = jsonObject.getAsJsonArray(arrayName) ?: return
        
        buildingsArray.forEach { element ->
            val building = element.asJsonObject
            val timer = building.get("timer")?.asInt
            
            if (timer != null && timer > 0) {
                val dataId = building.get("data").asInt
                val targetLevel = building.get("lvl").asInt
                val isGearUp = if(building.has("gear_up")) building.get("gear_up").asInt > 0 else false
                val isSupercharge = if(building.has("supercharge")) building.get("supercharge").asInt > 0 else false
                val isUsingBuilderPotion = if(building.has("helper_recurrent")) building.get("helper_recurrent").asBoolean else false
                
                val name = gameDataManager.getNameById(dataId)
                val entity = gameDataManager.getEntityById(dataId)
                val type = entity?.type ?: "Building"
                val resource = entity?.upgrade_resource
                
                upgrades.add(ParsedUpgrade(
                    id = "${villageType.name}_building_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name,
                    type = type,
                    currentLevel = targetLevel, // 'lvl' in JSON is Current Level
                    targetLevel = targetLevel + 1, // Upgrading TO next level
                    timerSeconds = timer,
                    progress = 0f, // Initial sync progress
                    villageType = villageType,
                    isUsingBuilderPotion = isUsingBuilderPotion,
                    isGearUp = isGearUp,
                    isSupercharge = isSupercharge,
                    resource = resource,
                    imageUrl = entity?.levelImages?.get((targetLevel + 1).toString()) ?: entity?.imageUrl
                ))
            }
        }
    }
    
    private fun parsePetsArray(jsonObject: JsonObject, upgrades: MutableList<ParsedUpgrade>) {
        if (!jsonObject.has("pets")) return
        val petsArray = jsonObject.getAsJsonArray("pets") ?: return
        
        petsArray.forEach { element ->
            val pet = element.asJsonObject
            val timer = pet.get("timer")?.asInt
            
            if (timer != null && timer > 0) {
                val dataId = pet.get("data").asInt
                val targetLevel = pet.get("lvl").asInt
                val name = gameDataManager.getNameById(dataId)
                val entity = gameDataManager.getEntityById(dataId)
                val resource = entity?.upgrade_resource
                
                upgrades.add(ParsedUpgrade(
                    id = "pet_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name, 
                    type = "Pet",
                    currentLevel = targetLevel,
                    targetLevel = targetLevel + 1,
                    timerSeconds = timer,
                    progress = 0f,
                    villageType = VillageType.HOME,
                    resource = resource,
                    imageUrl = entity?.levelImages?.get((targetLevel + 1).toString()) ?: entity?.imageUrl
                 ))
            }
        }
    }
    
    private fun parseHelpersArray(jsonObject: JsonObject, upgrades: MutableList<ParsedUpgrade>) {
        if (!jsonObject.has("helpers")) return
        val helpersArray = jsonObject.getAsJsonArray("helpers") ?: return
        
        helpersArray.forEach { element ->
            val helper = element.asJsonObject
            // Helpers usually have helper_cooldown if they are active
            val cooldown = helper.get("helper_cooldown")?.asInt ?: 0
            
            if (cooldown > 0) {
                val dataId = helper.get("data")?.asInt ?: 0
                val targetLevel = helper.get("lvl")?.asInt ?: 0
                val name = gameDataManager.getNameById(dataId)
                val entity = gameDataManager.getEntityById(dataId)
                val resource = entity?.upgrade_resource
                
                upgrades.add(ParsedUpgrade(
                    id = "helper_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name,
                    type = "Helper",
                    currentLevel = targetLevel,
                    targetLevel = targetLevel, // Usually helpers don't "upgrade" in the same sense, or it's just one level
                    timerSeconds = cooldown,
                    progress = 0f,
                    villageType = VillageType.HOME,
                    resource = resource,
                    imageUrl = entity?.levelImages?.get(targetLevel.toString()) ?: entity?.imageUrl
                ))
            }
        }
    }
    
    private fun parseSiegeArray(jsonObject: JsonObject, upgrades: MutableList<ParsedUpgrade>) {
        if (!jsonObject.has("siege_machines")) return
        val siegeArray = jsonObject.getAsJsonArray("siege_machines") ?: return
        
        siegeArray.forEach { element ->
            val siege = element.asJsonObject
            val timer = siege.get("timer")?.asInt
            
            if (timer != null && timer > 0) {
                val dataId = siege.get("data").asInt
                val targetLevel = siege.get("lvl").asInt
                val isUsingBuilderPotion = if(siege.has("helper_recurrent")) siege.get("helper_recurrent").asBoolean else false
                val name = gameDataManager.getNameById(dataId)
                val entity = gameDataManager.getEntityById(dataId)
                val resource = entity?.upgrade_resource
                
                upgrades.add(ParsedUpgrade(
                    id = "siege_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name, 
                    type = "Siege Machine",
                    currentLevel = targetLevel,
                    targetLevel = targetLevel + 1,
                    timerSeconds = timer,
                    progress = 0f,
                    villageType = VillageType.HOME,
                    isUsingBuilderPotion = isUsingBuilderPotion,
                    resource = resource,
                    imageUrl = entity?.levelImages?.get((targetLevel + 1).toString()) ?: entity?.imageUrl
                ))
            }
        }
    }
    
    companion object {
        fun formatSeconds(seconds: Int): String {
            val days = seconds / 86400
            val hours = (seconds % 86400) / 3600
            val minutes = (seconds % 3600) / 60
            val remainingSeconds = seconds % 60
            
            return when {
                days > 0 -> "${days}d ${hours}h ${minutes}m ${remainingSeconds}s"
                hours > 0 -> "${hours}h ${minutes}m ${remainingSeconds}s"
                minutes > 0 -> "${minutes}m ${remainingSeconds}s"
                else -> "${remainingSeconds}s"
            }
        }
    }
}
