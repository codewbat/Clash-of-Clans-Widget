package com.example.cocwidget.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class UpgradeType {
    BUILDING,
    TROOP,
    HERO,
    SPELL,
    PET,
    SIEGE,
    EQUIPMENT,
    TRAP
}

@Serializable
enum class VillageType {
    HOME,
    BUILDER_BASE
}

enum class UpgradeCategory {
    BUILDER,
    LAB,
    PET
}

val UpgradeType.category: UpgradeCategory
    get() = when (this) {
        UpgradeType.BUILDING, UpgradeType.HERO, UpgradeType.TRAP, UpgradeType.EQUIPMENT -> UpgradeCategory.BUILDER
        UpgradeType.TROOP, UpgradeType.SPELL, UpgradeType.SIEGE -> UpgradeCategory.LAB
        UpgradeType.PET -> UpgradeCategory.PET
    }

@Serializable
data class UpgradeItem(
    val id: String = UUID.randomUUID().toString(),
    val dataId: Int = 0, // Raw ID from CoC
    val name: String,
    val type: UpgradeType,
    val currentLevel: Int,
    val targetLevel: Int,
    val startTime: Long,
    val durationMinutes: Long,
    val village: VillageType = VillageType.HOME,
    val playerTag: String = "",
    val playerName: String = ""
) {
    val endTime: Long
        get() = startTime + (durationMinutes * 60 * 1000L)

    val progress: Float
        get() {
            val total = endTime - startTime
            val elapsed = System.currentTimeMillis() - startTime
            return if (total > 0) (elapsed.toFloat() / total).coerceIn(0.01f, 1f) else 1f
        }

    val isCompleted: Boolean
        get() = System.currentTimeMillis() >= endTime
}
