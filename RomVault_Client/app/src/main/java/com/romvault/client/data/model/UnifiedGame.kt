package com.romvault.client.data.model

enum class GameSyncState {
    CLOUD_ONLY,
    LOCAL_ONLY,
    SYNCED
}

data class UnifiedRomItem(
    val name: String,
    val relativePath: String,
    val sizeBytes: Long,
    val contentType: String, // GAME, UPDATE, DLC, SAVE
    val existsOnCloud: Boolean,
    val existsOnLocal: Boolean,
    val cloudRomItem: RomItem? = null,
    val localRomItem: RomItem? = null
)

data class UnifiedGame(
    val gameName: String,
    val console: String,
    val folderPath: String,
    val syncState: GameSyncState,
    val totalSizeBytes: Long,
    val cloudEntry: GameEntry? = null,
    val localEntry: GameEntry? = null,
    val baseFiles: List<UnifiedRomItem> = emptyList(),
    val updates: List<UnifiedRomItem> = emptyList(),
    val dlcs: List<UnifiedRomItem> = emptyList(),
    val saves: List<UnifiedRomItem> = emptyList()
) {
    val hasCloudContent: Boolean get() = syncState == GameSyncState.CLOUD_ONLY || syncState == GameSyncState.SYNCED
    val hasLocalContent: Boolean get() = syncState == GameSyncState.LOCAL_ONLY || syncState == GameSyncState.SYNCED
    val missingLocalExtras: Boolean get() = (updates.any { it.existsOnCloud && !it.existsOnLocal }) || (dlcs.any { it.existsOnCloud && !it.existsOnLocal })
}
