package com.example.cocwidget.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.InputStream

class GameDataMapper(context: Context) {
    private val gson = Gson()
    // Map from dataId to Name
    private var idToNameMap: Map<Int, String> = emptyMap()
    
    data class MappingItem(
        val name: String,
        val dataId: Int
    )

    init {
        android.util.Log.d("CocWidgetDebug", "GameDataMapper: init")
        loadMappingData(context)
    }
    
    private fun loadMappingData(context: Context) {
        try {
            android.util.Log.d("CocWidgetDebug", "GameDataMapper: Opening asset game_mapping.json")
            val inputStream: InputStream = context.assets.open("game_mapping.json")
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            
            android.util.Log.d("CocWidgetDebug", "GameDataMapper: JSON read, length=${jsonString.length}. Parsing with Gson...")
            val type = object : TypeToken<List<MappingItem>>() {}.type
            val items: List<MappingItem> = gson.fromJson(jsonString, type)
            
            idToNameMap = items.associate { it.dataId to it.name }
            
            android.util.Log.d("CocWidgetDebug", "GameDataMapper: Parsing complete. Mapped ${idToNameMap.size} items.")
        } catch (e: Exception) {
            android.util.Log.e("CocWidgetDebug", "GameDataMapper: Error loading mapping data", e)
            e.printStackTrace()
        }
    }
    
    fun getNameById(id: Int, villageType: VillageType): String {
        return idToNameMap[id] ?: "Unknown Entity ($id)"
    }
    
    fun getTypeById(id: Int): String {
        // Simple heuristic based on ID ranges if needed, or default to generic.
        // The new mapping doesn't have "type".
        // We can try to infer or just return "Entity".
        // Or keep the old heuristics if valid?
        // User's ID ranges:
        // 1000xxx = Buildings
        // 1200xxx = Traps
        // 2800xxx = Heroes
        // 4000xxx = Siege/Troops? (Barbarian is 4000000)
        // 2600xxx = Spells
        // 7300xxx = Pets
        return when (id) {
            in 1000000..1000999 -> "Building"
            in 12000000..12009999 -> "Trap"
            in 28000000..28009999 -> "Hero"
            in 26000000..26009999 -> "Spell"
            in 73000000..73009999 -> "Pet"
            in 4000000..4009999 -> "Troop/Siege"
            else -> "Unknown"
        }
    }
    
    // Deprecated/Unused helper methods - removed to simplify as they were just wrappers
}
