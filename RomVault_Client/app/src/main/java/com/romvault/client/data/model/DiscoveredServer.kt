package com.romvault.client.data.model

data class DiscoveredServer(
    val name: String,
    val host: String,
    val port: Int,
    val pinRequired: Boolean = false,
    val lastSeenTimestamp: Long = System.currentTimeMillis()
)
