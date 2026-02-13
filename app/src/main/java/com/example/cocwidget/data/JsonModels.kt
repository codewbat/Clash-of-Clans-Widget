package com.example.cocwidget.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class CocResponse(
    val tag: String? = null,
    val name: String? = null,
    val timestamp: Long? = null,
    val buildings: List<CocItem>? = null,
    val heroes: List<CocItem>? = null,
    val spells: List<CocItem>? = null,
    val pets: List<CocItem>? = null,
    val siege_machines: List<CocItem>? = null,
    val equipment: List<CocItem>? = null,
    val traps: List<CocItem>? = null,
    val buildings2: List<CocItem>? = null, // Builder Base buildings
    val heroes2: List<CocItem>? = null, // Builder Base heroes
    val traps2: List<CocItem>? = null, // Builder Base traps
    val units: List<CocItem>? = null,
    val units2: List<CocItem>? = null,
    val helpers: List<CocItem>? = null
)

@Serializable
data class CocItem(
    val data: JsonElement? = null, // ID
    val id: JsonElement? = null, // ID
    val lvl: JsonElement? = null,
    val timer: JsonElement? = null, // Remaining seconds
    val helper_recurrent: Boolean? = null,
    val gear_up: JsonElement? = null,
    val helper_cooldown: JsonElement? = null
)

@Serializable
data class BuildingData(
    val _id: Int,
    val name: String,
    val info: String? = null,
    val type: String? = null,
    val upgrade_resource: String? = null,
    val village: String? = null,
    val imageUrl: String? = null,
    val levelImages: Map<String, String>? = null,
    val levels: List<BuildingLevel>? = null
)

@Serializable
data class BuildingLevel(
    val level: Int,
    val build_cost: Long? = null,
    val build_time: Int? = null, // in seconds for buildings/traps
    val upgrade_time: Int? = null, // in seconds for troops/heroes/spells/pets
    val upgrade_cost: JsonElement? = null, // can be Int or Object (ores)
    val hitpoints: Int? = null,
    val dps: Int? = null,
    val required_townhall: Int? = null
)

@Serializable
data class GameMetadata(
    val buildings: List<BuildingData> = emptyList(),
    val traps: List<BuildingData> = emptyList(),
    val troops: List<BuildingData> = emptyList(),
    val heroes: List<BuildingData> = emptyList(),
    val spells: List<BuildingData> = emptyList(),
    val equipment: List<BuildingData> = emptyList(),
    val pets: List<BuildingData> = emptyList(),
    val helpers: List<BuildingData> = emptyList()
)
