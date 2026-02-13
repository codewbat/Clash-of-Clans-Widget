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
    TRAP,
    HELPER
}

@Serializable
enum class ProgressStage {
    JUST_STARTED, EARLY, MID, FINAL, COMPLETE
}

enum class ItemType {
    BUILDING, TRAP, TROOP, HERO, SPELL, PET, EQUIPMENT
}

@Serializable
enum class VillageType {
    HOME,
    BUILDER_BASE
}

enum class UpgradeCategory {
    BUILDER,
    LAB,
    PET,
    HELPER
}

val UpgradeType.category: UpgradeCategory
    get() = when (this) {
        UpgradeType.BUILDING, UpgradeType.HERO, UpgradeType.TRAP, UpgradeType.EQUIPMENT -> UpgradeCategory.BUILDER
        UpgradeType.TROOP, UpgradeType.SPELL, UpgradeType.SIEGE -> UpgradeCategory.LAB
        UpgradeType.PET -> UpgradeCategory.PET
        UpgradeType.HELPER -> UpgradeCategory.HELPER
    }

fun UpgradeType.toItemType(): ItemType = when(this) {
    UpgradeType.BUILDING -> ItemType.BUILDING
    UpgradeType.TRAP -> ItemType.TRAP
    UpgradeType.TROOP -> ItemType.TROOP
    UpgradeType.HERO -> ItemType.HERO
    UpgradeType.SPELL -> ItemType.SPELL
    UpgradeType.PET -> ItemType.PET
    UpgradeType.EQUIPMENT -> ItemType.EQUIPMENT
    UpgradeType.SIEGE -> ItemType.TROOP // Map Siege to Troop
    UpgradeType.HELPER -> ItemType.BUILDING // Map Helper to Building for now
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
    val playerName: String = "",
    val resource: String? = null, // Gold, Elixir, Dark Elixir, etc.
    val imageUrl: String? = null,
    val totalSeconds: Long = 0
) {
    val durationToUse: Long
        get() = if (totalSeconds > 0L) totalSeconds else durationMinutes * 60L

    val endTime: Long
        get() = startTime + (durationToUse * 1000L)

    val progress: Float
        get() {
            val total = durationToUse * 1000L
            val elapsed = System.currentTimeMillis() - startTime
            return if (total > 0) (elapsed.toFloat() / total).coerceIn(0f, 1f) else 1f
        }

    val stage: ProgressStage
        get() {
            val p = progress * 100f
            return when {
                p >= 100f -> ProgressStage.COMPLETE
                p >= 67f -> ProgressStage.FINAL
                p >= 34f -> ProgressStage.MID
                p > 0f -> ProgressStage.EARLY
                else -> ProgressStage.JUST_STARTED
            }
        }

    val isCompleted: Boolean
        get() = System.currentTimeMillis() >= endTime
}
