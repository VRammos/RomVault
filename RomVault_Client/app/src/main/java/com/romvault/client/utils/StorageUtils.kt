package com.romvault.client.utils

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File

object StorageUtils {

    /**
     * Converts an OpenDocumentTree Uri (e.g. primary:ROMs/Switch or 1234-5678:ROMs/Switch)
     * into a direct filesystem path.
     */
    fun getAbsolutePathFromTreeUri(context: Context, uri: Uri): String? {
        val docId = try {
            DocumentsContract.getTreeDocumentId(uri)
        } catch (e: Exception) {
            null
        } ?: return null

        val split = docId.split(":")
        if (split.isEmpty()) return null

        val type = split[0]
        val subPath = if (split.size > 1) split[1] else ""

        val rawPath = if ("primary".equals(type, ignoreCase = true)) {
            val root = Environment.getExternalStorageDirectory().absolutePath
            if (subPath.isBlank()) root else "$root/$subPath"
        } else {
            val root = "/storage/$type"
            if (subPath.isBlank()) root else "$root/$subPath"
        }

        // Clean up redundant trailing or duplicate slashes
        val file = File(rawPath).canonicalFile
        return file.absolutePath
    }

    /**
     * Formats bytes into human readable String (e.g., 1.45 GB, 500 MB).
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return String.format("%.2f %s", value, units[digitGroups])
    }

    /**
     * Formats speed in bytes/sec into human readable String (e.g. 104.5 MB/s).
     */
    fun formatSpeed(speedBytesPerSec: Long): String {
        return "${formatFileSize(speedBytesPerSec)}/s"
    }

    /**
     * Formats estimated remaining time in seconds to HH:MM:SS or MM:SS.
     */
    fun formatEta(remainingBytes: Long, speedBytesPerSec: Long): String {
        if (speedBytesPerSec <= 0 || remainingBytes <= 0) return "--:--"
        val totalSec = remainingBytes / speedBytesPerSec
        val hours = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }
}
