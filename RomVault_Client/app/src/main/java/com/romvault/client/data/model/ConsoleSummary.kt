package com.romvault.client.data.model

data class ConsoleSummary(
    val console: String,
    val gameCount: Int,
    val totalSizeBytes: Long,
    val cloudCount: Int,
    val localCount: Int,
    val syncedCount: Int,
    val games: List<UnifiedGame> = emptyList()
)
