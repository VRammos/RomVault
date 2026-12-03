package com.romvault.app.network

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtils {

    private val PREFERRED_INTERFACES = setOf(
        "wlan0", "wlan", "ap0", "ap", "softap0", "softap", "rndis0", "rndis", "ncm0", "ncm", "eth0", "eth"
    )

    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: return "127.0.0.1"

            // 1. First pass: look for exact/prefix matches on preferred network interfaces
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()

                val isPreferred = PREFERRED_INTERFACES.any { pref -> name == pref || name.startsWith(pref) }
                if (isPreferred) {
                    val addresses = iface.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val addr = addresses.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val hostAddress = addr.hostAddress
                            if (hostAddress != null && hostAddress != "0.0.0.0") {
                                return hostAddress
                            }
                        }
                    }
                }
            }

            // 2. Second pass: fallback to any active non-loopback IPv4 address
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val hostAddress = addr.hostAddress
                        if (hostAddress != null && hostAddress != "0.0.0.0") {
                            return hostAddress
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return "127.0.0.1"
    }

    fun getNetworkTypeName(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: return "Loopback"
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val hostAddress = addr.hostAddress
                        if (hostAddress != null && hostAddress != "0.0.0.0") {
                            val name = iface.name.lowercase()
                            return when {
                                name.startsWith("wlan") -> "Wi-Fi"
                                name.startsWith("ap") || name.startsWith("softap") -> "Hotspot"
                                name.startsWith("rndis") || name.startsWith("ncm") -> "USB Tethering"
                                name.startsWith("eth") -> "Ethernet"
                                name.startsWith("p2p") -> "Wi-Fi Direct"
                                name.startsWith("rmnet") || name.startsWith("ccmni") -> "Cellular"
                                else -> "Network (${iface.name})"
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "Offline / Loopback"
    }

    fun parseSafUriToAbsolutePath(context: Context, uri: Uri): String? {
        try {
            val documentId = try {
                if (DocumentsContract.isTreeUri(uri)) {
                    DocumentsContract.getTreeDocumentId(uri)
                } else {
                    DocumentsContract.getDocumentId(uri)
                }
            } catch (e: Exception) {
                uri.path
            } ?: return null

            val primaryPrefix = "primary:"
            if (documentId.startsWith(primaryPrefix, ignoreCase = true)) {
                val subPath = documentId.substring(primaryPrefix.length)
                val externalStorage = Environment.getExternalStorageDirectory().absolutePath
                val fullPath = if (subPath.isEmpty()) externalStorage else "$externalStorage/$subPath"
                val file = File(fullPath)
                if (file.exists()) {
                    return file.absolutePath
                }
                return fullPath
            }

            if (documentId.contains(":")) {
                val parts = documentId.split(":", limit = 2)
                val uuid = parts[0]
                val subPath = if (parts.size > 1) parts[1] else ""
                val fullPath = if (subPath.isEmpty()) "/storage/$uuid" else "/storage/$uuid/$subPath"
                val file = File(fullPath)
                if (file.exists()) {
                    return file.absolutePath
                }
                return fullPath
            }

            val path = uri.path
            if (path != null) {
                val file = File(path)
                if (file.exists()) return file.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
