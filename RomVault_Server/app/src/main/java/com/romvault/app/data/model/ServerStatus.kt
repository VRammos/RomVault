package com.romvault.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ServerStatus(
    val isRunning: Boolean = false,
    val ipAddress: String = "127.0.0.1",
    val port: Int = 8080,
    val pin: String = "1234",
    val activeTransfers: Int = 0,
    val totalRoms: Int = 0
)
