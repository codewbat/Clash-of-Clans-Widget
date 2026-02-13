package com.example.cocwidget.data

import java.util.Date

class ProgressCalculator(private val gameDataManager: GameDataManager) {
    
    data class UpgradeProgress(
        val itemId: Int,
        val itemName: String,
        val currentLevel: Int,
        val targetLevel: Int,
        val totalTimeSeconds: Long,
        val elapsedSeconds: Long,
        val remainingSeconds: Long,
        val percentage: Float,
        val completionTime: Date,
        val stage: ProgressStage,
        val resourceType: String?
    )
    
    fun calculateProgress(
        itemId: Int,
        itemType: ItemType,
        currentLevel: Int,
        targetLevel: Int,
        startTimeMs: Long
    ): UpgradeProgress {
        val itemName = gameDataManager.getNameById(itemId)
        val entity = gameDataManager.getEntityById(itemId)
        val totalTimeSeconds = getTotalUpgradeTime(itemId, itemType, targetLevel)
        
        val currentTimestamp = System.currentTimeMillis()
        val elapsedMs = (currentTimestamp - startTimeMs).coerceAtLeast(0L)
        val elapsedSeconds = elapsedMs / 1000
        
        val remainingSeconds = (totalTimeSeconds - elapsedSeconds).coerceAtLeast(0L)
        val percentage = if (totalTimeSeconds > 0) {
            (elapsedSeconds.toFloat() / totalTimeSeconds.toFloat() * 100f).coerceIn(0f, 100f)
        } else {
            100f
        }
        
        val stage = when {
            percentage >= 100f -> ProgressStage.COMPLETE
            percentage >= 67f -> ProgressStage.FINAL
            percentage >= 34f -> ProgressStage.MID
            percentage > 0f -> ProgressStage.EARLY
            else -> ProgressStage.JUST_STARTED
        }
        
        val completionTime = Date(startTimeMs + (totalTimeSeconds * 1000))
        
        return UpgradeProgress(
            itemId = itemId,
            itemName = itemName,
            currentLevel = currentLevel,
            targetLevel = targetLevel,
            totalTimeSeconds = totalTimeSeconds,
            elapsedSeconds = elapsedSeconds,
            remainingSeconds = remainingSeconds,
            percentage = percentage,
            completionTime = completionTime,
            stage = stage,
            resourceType = entity?.upgrade_resource
        )
    }
    
    fun getTotalUpgradeTime(
        itemId: Int,
        itemType: ItemType,
        targetLevel: Int
    ): Long {
        return gameDataManager.getUpgradeTimeById(itemId, targetLevel).toLong()
    }
}
