package com.romvault.client.data.model

import kotlinx.serialization.Serializable

@Serializable
data class RomItem(
    val id: String = "",
    val name: String = "",
    val console: String = "",
    val extension: String = "",
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val relativePath: String = "",
    val folder: String = "",
    val contentType: String = "GAME"
)

@Serializable
data class GameEntry(
    val gameName: String = "",
    val console: String = "",
    val folderPath: String = "",
    val totalSizeBytes: Long = 0L,
    val baseFiles: List<RomItem> = emptyList(),
    val updates: List<RomItem> = emptyList(),
    val dlcs: List<RomItem> = emptyList(),
    val saves: List<RomItem> = emptyList()
)

@Serializable
data class ConsoleLibrary(
    val console: String = "",
    val games: List<GameEntry> = emptyList()
)

@Serializable
data class ServerStatus(
    val isRunning: Boolean = false,
    val ipAddress: String = "127.0.0.1",
    val port: Int = 8080,
    val pin: String = "1234",
    val activeTransfers: Int = 0,
    val totalRoms: Int = 0
)

@Serializable
data class TransferProgress(
    val fileName: String = "",
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L
)

@Serializable
data class UploadResponse(
    val status: String = "",
    val file: String = "",
    val size: Long = 0L
)
