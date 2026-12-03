package com.romvault.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class GameEntry(
    val gameName: String,
    val console: String,
    val folderPath: String = "",
    val totalSizeBytes: Long = 0L,
    val baseFiles: List<RomItem> = emptyList(),
    val updates: List<RomItem> = emptyList(),
    val dlcs: List<RomItem> = emptyList(),
    val saves: List<RomItem> = emptyList()
)

@Serializable
data class ConsoleLibrary(
    val console: String,
    val games: List<GameEntry> = emptyList()
)
