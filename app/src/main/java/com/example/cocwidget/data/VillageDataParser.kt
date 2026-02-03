package com.example.cocwidget.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.*

class VillageDataParser(private val mapper: GameDataMapper) {
    
    data class ParsedUpgrade(
        val id: String,
        val dataId: Int,
        val name: String,
        val type: String,
        val currentLevel: Int,
        val targetLevel: Int,
        val timerSeconds: Int,
        val villageType: VillageType,
        val isUsingBuilderPotion: Boolean = false,
        val isGearUp: Boolean = false,
        val isSupercharge: Boolean = false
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
        
        val progress: Float
            get() {
                // Heuristic: Assume max upgrade time is ~16 days (standard high level).
                // This gives a visual "closeness to completion" without knowing exact total.
                val maxSeconds = 16 * 24 * 60 * 60 // 16 days in seconds
                
                // If remaining is more than max, show 5%. Otherwise calculate ratio.
                val ratio = 1f - (timerSeconds.toFloat() / maxSeconds)
                return ratio.coerceIn(0.05f, 1f)
            }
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
                
                val name = mapper.getNameById(dataId, villageType)
                val type = mapper.getTypeById(dataId)
                
                upgrades.add(ParsedUpgrade(
                    id = "${villageType.name}_building_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name,
                    type = type,
                    currentLevel = targetLevel, // 'lvl' in JSON is Current Level
                    targetLevel = targetLevel + 1, // Upgrading TO next level
                    timerSeconds = timer,
                    villageType = villageType,
                    isUsingBuilderPotion = isUsingBuilderPotion,
                    isGearUp = isGearUp,
                    isSupercharge = isSupercharge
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
                val name = mapper.getNameById(dataId, VillageType.HOME)
                
                upgrades.add(ParsedUpgrade(
                    id = "pet_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name, // getNameById handles pets too now
                    type = "Pet",
                    currentLevel = targetLevel,
                    targetLevel = targetLevel + 1,
                    timerSeconds = timer,
                    villageType = VillageType.HOME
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
                val name = mapper.getNameById(dataId, VillageType.HOME)
                
                upgrades.add(ParsedUpgrade(
                    id = "siege_${dataId}_${targetLevel}",
                    dataId = dataId,
                    name = name, // getNameById handles siege too now
                    type = "Siege Machine",
                    currentLevel = targetLevel,
                    targetLevel = targetLevel + 1,
                    timerSeconds = timer,
                    villageType = VillageType.HOME,
                    isUsingBuilderPotion = isUsingBuilderPotion
                ))
            }
        }
    }
    
    companion object {
        fun formatSeconds(seconds: Int): String {
            val days = seconds / 86400
            val hours = (seconds % 86400) / 3600
            val minutes = (seconds % 3600) / 60
            
            return when {
                days > 0 -> "${days}d ${hours}h ${minutes}m"
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m"
                else -> "Complete!"
            }
        }
    }
}
