package com.example.cocwidget.data

import kotlinx.serialization.Serializable

@Serializable
data class WidgetCache(
    val timestamp: Long,
    val lastUpdateText: String,
    val builderActive: Int,
    val totalBuilders: Int,
    val activeCount: Int,
    val homeCount: Int,
    val builderBaseCount: Int,
    // Store the raw list of active upgrades to re-render UI
    val upgradesJson: String
) {
    fun isExpired(): Boolean {
        // Reduced TTL to 10 seconds since we have a 5s sync loop? 
        // User suggested 30s. I'll stick to 30s, but invalidation in Repo ensures freshness on data change.
        // However, for the "countdown" to look smooth, we might relying on re-rendering. 
        // If we cache the list, we avoid DB query, but we still re-render the Glance composition. 
        // This is fine. The "Timer" logic happens during render (formatDuration uses current time).
        val CACHE_TTL = 30000L 
        return System.currentTimeMillis() - timestamp > CACHE_TTL
    }
}
