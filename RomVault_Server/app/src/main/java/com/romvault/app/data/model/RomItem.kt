package com.romvault.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class RomItem(
    val id: String,
    val name: String,
    val console: String,
    val extension: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val relativePath: String,
    val folder: String = "",
    val contentType: String = "GAME"
)
