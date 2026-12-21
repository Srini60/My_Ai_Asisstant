package com.cachesweep.cleaner.util

import java.util.Locale

object FormatUtils {
    private const val KB = 1024.0
    private const val MB = KB * 1024.0
    private const val GB = MB * 1024.0

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe == 0L -> "0 B"
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / KB)
            safe < 1024L * 1024L * 1024L -> {
                val value = safe / MB
                if (value >= 100.0) {
                    String.format(Locale.US, "%.0f MB", value)
                } else {
                    String.format(Locale.US, "%.1f MB", value)
                }
            }
            else -> String.format(Locale.US, "%.2f GB", safe / GB)
        }
    }

    fun splitBytesValueAndUnit(bytes: Long): Pair<String, String> {
        val formatted = formatBytes(bytes)
        val idx = formatted.indexOf(' ')
        return if (idx == -1) formatted to "" else formatted.substring(0, idx) to formatted.substring(idx + 1)
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return if (minutes > 0L) {
            "${minutes}m ${seconds}s"
        } else {
            "${seconds}s"
        }
    }
}
