package com.cachesweep.cleaner

import com.cachesweep.cleaner.model.OemType
import com.cachesweep.cleaner.service.OemProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OemProfilesTest {

    @Test
    fun detectOem_identifiesMajorManufacturers() {
        assertEquals(OemType.SAMSUNG_ONE_UI, OemProfiles.detectOem("samsung", "samsung"))
        assertEquals(OemType.XIAOMI_MIUI, OemProfiles.detectOem("Xiaomi", "Redmi"))
        assertEquals(OemType.XIAOMI_MIUI, OemProfiles.detectOem("Xiaomi", "POCO"))
        assertEquals(OemType.ONEPLUS_OXYGEN, OemProfiles.detectOem("OnePlus", "OnePlus"))
        assertEquals(OemType.OPPO_COLOROS, OemProfiles.detectOem("OPPO", "realme"))
        assertEquals(OemType.VIVO_FUNTOUCH, OemProfiles.detectOem("vivo", "iQOO"))
        assertEquals(OemType.NOTHING_OS, OemProfiles.detectOem("Nothing", "Nothing"))
        assertEquals(OemType.MOTOROLA, OemProfiles.detectOem("motorola", "motorola"))
        assertEquals(OemType.PIXEL_AOSP, OemProfiles.detectOem("Google", "google"))
        assertEquals(OemType.PIXEL_AOSP, OemProfiles.detectOem(null, null))
    }

    @Test
    fun clearCacheSafety_acceptsClearCacheAndRejectsDangerousLabels() {
        assertTrue(OemProfiles.isSafeClearCacheLabel("Clear cache"))
        assertTrue(OemProfiles.isSafeClearCacheLabel("  CLEAR   CACHE  "))
        assertTrue(OemProfiles.isSafeClearCacheLabel("Empty cache"))
        assertTrue(OemProfiles.isSafeClearCacheLabel("Limpiar caché"))
        assertTrue(OemProfiles.isSafeClearCacheLabel("Effacer le cache"))
        assertTrue(OemProfiles.isSafeClearCacheLabel("캐시 삭제"))
        assertTrue(OemProfiles.isSafeClearCacheLabel("कैश साफ़ करें"))

        // Critical: MUST never accept data-wiping or destructive actions!
        assertFalse(OemProfiles.isSafeClearCacheLabel("Clear storage"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Clear data"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Clear all data"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Manage space"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Manage storage"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Uninstall"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Force stop"))
        assertFalse(OemProfiles.isSafeClearCacheLabel("Clear cache and data"))
        assertTrue(OemProfiles.isSafeClearCacheMenuOption("Clear cache"))
        assertFalse(OemProfiles.isSafeClearCacheMenuOption("Clear cache and data"))
        assertFalse(OemProfiles.isSafeClearCacheMenuOption("Clear all data"))
    }

    @Test
    fun miuiConfirmDialog_allowsOnlyCacheDialogs() {
        assertTrue(OemProfiles.isSafeCacheConfirmDialogText("Clear cache? Cached files will be deleted. Cancel OK"))
        assertFalse(OemProfiles.isSafeCacheConfirmDialogText("Delete all data? All accounts and databases will be permanently deleted."))
        assertFalse(OemProfiles.isSafeCacheConfirmDialogText("Confirm action Cancel OK"))
    }

    @Test
    fun storageEntryDetection_handlesOemVariations() {
        assertTrue(OemProfiles.isStorageEntryLabel("Storage & cache"))
        assertTrue(OemProfiles.isStorageEntryLabel("Storage"))
        assertTrue(OemProfiles.isStorageEntryLabel("Storage usage"))
        assertFalse(OemProfiles.isStorageEntryLabel("Clear storage"))
        assertFalse(OemProfiles.isStorageEntryLabel("Manage storage"))
    }

    @Test
    fun miuiProfile_enablesTwoStepSheetFlag() {
        assertTrue(OemProfiles.configFor(OemType.XIAOMI_MIUI).usesMiuiClearDataSheet)
        assertFalse(OemProfiles.configFor(OemType.SAMSUNG_ONE_UI).usesMiuiClearDataSheet)
        assertFalse(OemProfiles.configFor(OemType.PIXEL_AOSP).usesMiuiClearDataSheet)
    }
}
