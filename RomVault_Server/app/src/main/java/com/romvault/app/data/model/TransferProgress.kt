package com.romvault.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class TransferProgress(
    val fileName: String,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long = 0L
)
