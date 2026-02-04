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
    val units2: List<CocItem>? = null
)

@Serializable
data class CocItem(
    val data: JsonElement? = null, // ID
    val id: JsonElement? = null, // ID
    val lvl: JsonElement? = null,
    val timer: JsonElement? = null, // Remaining seconds
    val helper_recurrent: Boolean? = null,
    val gear_up: JsonElement? = null
)
