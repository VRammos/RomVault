package com.romvault.client.data.model

import java.util.UUID

enum class TransferDirection {
    DOWNLOAD,
    UPLOAD
}

enum class TransferStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class TransferTask(
    val id: String = UUID.randomUUID().toString(),
    val direction: TransferDirection,
    val fileName: String,
    val relativePath: String,
    val destDirPath: String = "",
    val localFilePath: String? = null,
    val console: String = "",
    val gameName: String = "",
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: TransferStatus = TransferStatus.PENDING,
    val errorMessage: String? = null,
    val deleteAfterUpload: Boolean = false,
    val deleteFromServerAfterDownload: Boolean = false,
    val contentType: String = "GAME"
) {
    val progressPercent: Float
        get() = if (totalBytes > 0) (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}
