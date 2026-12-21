package com.cachesweep.cleaner

import com.cachesweep.cleaner.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatBytes_handlesAllRanges() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("0 B", FormatUtils.formatBytes(-100L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("2.0 KB", FormatUtils.formatBytes(2048L))
        assertEquals("12.5 MB", FormatUtils.formatBytes((12.5 * 1024 * 1024).toLong()))
        assertEquals("250 MB", FormatUtils.formatBytes(250L * 1024 * 1024))
        assertEquals("1.50 GB", FormatUtils.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun splitBytesValueAndUnit_splitsCorrectly() {
        assertEquals("12.5" to "MB", FormatUtils.splitBytesValueAndUnit((12.5 * 1024 * 1024).toLong()))
        assertEquals("0" to "B", FormatUtils.splitBytesValueAndUnit(0L))
    }

    @Test
    fun formatDuration_formatsSecondsAndMinutes() {
        assertEquals("0s", FormatUtils.formatDuration(0L))
        assertEquals("42s", FormatUtils.formatDuration(42_300L))
        assertEquals("1m 15s", FormatUtils.formatDuration(75_000L))
    }
}
