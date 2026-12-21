package com.cachesweep.cleaner.service

import android.os.Build
import com.cachesweep.cleaner.model.OemType
import java.util.Locale

data class OemProfileConfig(
    val type: OemType,
    val settingsPackages: Set<String>,
    val storageEntryLabels: List<String>,
    val storageEntryViewIds: List<String>,
    val clearCacheLabels: List<String>,
    val clearCacheViewIds: List<String>,
    val usesMiuiClearDataSheet: Boolean = false,
)

object OemProfiles {

    val ALLOWED_SETTINGS_PACKAGES: Set<String> = setOf(
        "com.android.settings",
        "com.samsung.android.settings",
        "com.samsung.android.lool",
        "com.miui.securitycenter",
        "com.oplus.appdetail",
        "com.coloros.safecenter",
        "com.coloros.appdetail",
        "com.oneplus.security",
        "com.iqoo.secure",
        "com.vivo.abe",
        "com.vivo.permissionmanager",
        "com.huawei.systemmanager",
        "com.hihonor.systemmanager",
    )

    private val COMMON_STORAGE_ENTRY_LABELS: List<String> = listOf(
        "storage & cache",
        "storage and cache",
        "storage usage",
        "storage",
        "internal storage",
        "app storage",
        // Multilingual common labels
        "स्टोरेज और कैश",
        "स्टोरेज",
        "almacenamiento y caché",
        "almacenamiento",
        "uso de almacenamiento",
        "espace de stockage et cache",
        "stockage et cache",
        "stockage",
        "speicher & cache",
        "speicher und cache",
        "speicher",
        "spazio di archiviazione e cache",
        "archiviazione",
        "armazenamento e cache",
        "armazenamento",
        "хранилище и кэш",
        "хранилище",
        "память",
        "存储空间和缓存",
        "存储空间",
        "儲存空間與快取",
        "儲存空間",
        "ストレージとキャッシュ",
        "ストレージ",
        "저장공간 및 캐시",
        "저장공간",
        "depolama ve önbellek",
        "depolama",
        "التخزين وذاكرة التخزين المؤقت",
        "التخزين",
    )

    private val COMMON_CLEAR_CACHE_LABELS: List<String> = listOf(
        "clear cache",
        "empty cache",
        "delete cache",
        "clean cache",
        "wipe cache",
        // Multilingual common labels
        "कैश साफ़ करें",
        "कैश साफ करें",
        "कैश मिटाएं",
        "limpiar caché",
        "borrar caché",
        "vaciar caché",
        "limpar cache",
        "apagar cache",
        "effacer le cache",
        "vider le cache",
        "cache leeren",
        "cache löschen",
        "svuota cache",
        "cancella cache",
        "очистить кэш",
        "очистити кеш",
        "清除缓存",
        "清空缓存",
        "清除快取",
        "キャッシュを削除",
        "キャッシュを消去",
        "캐시 삭제",
        "캐시 지우기",
        "önbelleği temizle",
        "ön belleği temizle",
        "مسح ذاكرة التخزين المؤقت",
        "hapus cache",
        "bersihkan cache",
        "xóa bộ nhớ đệm",
        "ล้างแคช",
        "wyczyść pamięć podręczną",
    )

    private val DANGEROUS_LABELS: List<String> = listOf(
        "clear storage",
        "clear all data",
        "clear data",
        "delete data",
        "delete all",
        "erase data",
        "manage space",
        "manage storage",
        "app data",
        "reset app",
        "uninstall",
        "force stop",
        "disable",
        "archive",
        // Multilingual dangerous labels
        "डेटा साफ़ करें",
        "डेटा मिटाएं",
        "स्टोरेज साफ़ करें",
        "अनइंस्टॉल",
        "जबरन रोकें",
        "borrar datos",
        "borrar almacenamiento",
        "limpiar datos",
        "administrar espacio",
        "desinstalar",
        "forzar detención",
        "effacer les données",
        "effacer l'espace de stockage",
        "gérer l'espace",
        "désinstaller",
        "forcer l'arrêt",
        "speicherinhalt löschen",
        "daten löschen",
        "speicherplatz verwalten",
        "deinstallieren",
        "beenden erzwingen",
        "cancella archivio",
        "cancella dati",
        "disinstalla",
        "limpar armazenamento",
        "limpar dados",
        "очистить хранилище",
        "удалить все данные",
        "удалить данные",
        "управлять местом",
        "удалить",
        "остановить",
        "清除存储空间",
        "清除全部数据",
        "清除数据",
        "管理空间",
        "卸载",
        "强行停止",
        "清除儲存空間",
        "清除所有資料",
        "清除資料",
        "ストレージを消去",
        "データを消去",
        "アンインストール",
        "強制停止",
        "저장공간 삭제",
        "데이터 삭제",
        "설치 삭제",
        "강제 중지",
        "depolamayı temizle",
        "verileri temizle",
        "tüm verileri sil",
        "kaldır",
        "durmaya zorla",
        "مسح مساحة التخزين",
        "مسح البيانات",
        "إلغاء التثبيت",
        "hapus penyimpanan",
        "hapus data",
        "copot pemasangan",
    )

    private val CACHE_CONFIRM_KEYWORDS: List<String> = listOf(
        "cache",
        "कैश",
        "कॅश",
        "caché",
        "käs",
        "кэш",
        "кеш",
        "缓存",
        "快取",
        "キャッシュ",
        "캐시",
        "önbellek",
        "الذاكرة المؤقتة",
        "bộ nhớ đệm",
        "แคช",
        "pamięć podręczn",
    )

    private val POSITIVE_CONFIRM_LABELS: List<String> = listOf(
        "ok",
        "confirm",
        "clear",
        "delete",
        "yes",
        "ठीक है",
        "साफ़ करें",
        "aceptar",
        "borrar",
        "confirmer",
        "löschen",
        "conferma",
        "limpar",
        "ок",
        "очистить",
        "确定",
        "清除",
        "確定",
        "削除",
        "확인",
        "tamam",
        "temizle",
        "موافق",
        "hapus",
    )

    private val MIUI_CLEAR_DATA_TRIGGER_LABELS: List<String> = listOf(
        "clear data",
        "clear all",
        "डेटा साफ़ करें",
        "borrar datos",
        "effacer les données",
        "daten löschen",
        "limpar dados",
        "очистить",
        "清除数据",
        "清除資料",
        "データを消去",
        "데이터 삭제",
        "verileri temizle",
        "مسح البيانات",
        "hapus data",
    )

    fun detectOem(
        manufacturer: String? = Build.MANUFACTURER,
        brand: String? = Build.BRAND,
    ): OemType {
        val m = manufacturer.orEmpty().lowercase(Locale.ROOT)
        val b = brand.orEmpty().lowercase(Locale.ROOT)
        val combined = "$m $b"
        return when {
            "samsung" in combined -> OemType.SAMSUNG_ONE_UI
            "xiaomi" in combined || "redmi" in combined || "poco" in combined -> OemType.XIAOMI_MIUI
            "oneplus" in combined -> OemType.ONEPLUS_OXYGEN
            "oppo" in combined || "realme" in combined || "oplus" in combined -> OemType.OPPO_COLOROS
            "vivo" in combined || "iqoo" in combined -> OemType.VIVO_FUNTOUCH
            "nothing" in combined -> OemType.NOTHING_OS
            "motorola" in combined || "moto" in combined -> OemType.MOTOROLA
            "huawei" in combined || "honor" in combined -> OemType.HUAWEI_HONOR
            "google" in combined || "pixel" in combined -> OemType.PIXEL_AOSP
            else -> OemType.PIXEL_AOSP
        }
    }

    fun resolveOem(override: OemType): OemType =
        if (override == OemType.AUTO) detectOem() else override

    fun configFor(type: OemType): OemProfileConfig {
        val resolved = resolveOem(type)
        val baseStorageViewIds = listOf(
            "android:id/title",
        )
        val baseCacheViewIds = listOf(
            "com.android.settings:id/clear_cache_button",
            "com.android.settings:id/button_clear_cache",
            "com.oplus.appdetail:id/clear_cache",
            "com.coloros.appdetail:id/clear_cache",
            "com.samsung.android.settings:id/clear_cache_button",
        )

        return when (resolved) {
            OemType.SAMSUNG_ONE_UI -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf("com.android.settings", "com.samsung.android.settings", "com.samsung.android.lool"),
                storageEntryLabels = listOf("storage") + COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds,
            )

            OemType.XIAOMI_MIUI -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf("com.miui.securitycenter", "com.android.settings"),
                storageEntryLabels = listOf("storage") + COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds + listOf("com.miui.securitycenter:id/clear_cache"),
                usesMiuiClearDataSheet = true,
            )

            OemType.ONEPLUS_OXYGEN, OemType.OPPO_COLOROS -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf(
                    "com.android.settings",
                    "com.oplus.appdetail",
                    "com.coloros.appdetail",
                    "com.coloros.safecenter",
                    "com.oneplus.security",
                ),
                storageEntryLabels = listOf("storage usage") + COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds,
            )

            OemType.VIVO_FUNTOUCH -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf("com.android.settings", "com.iqoo.secure", "com.vivo.abe", "com.vivo.permissionmanager"),
                storageEntryLabels = COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds,
            )

            OemType.HUAWEI_HONOR -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf("com.android.settings", "com.huawei.systemmanager", "com.hihonor.systemmanager"),
                storageEntryLabels = listOf("storage") + COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds,
            )

            else -> OemProfileConfig(
                type = resolved,
                settingsPackages = setOf("com.android.settings"),
                storageEntryLabels = COMMON_STORAGE_ENTRY_LABELS,
                storageEntryViewIds = baseStorageViewIds,
                clearCacheLabels = COMMON_CLEAR_CACHE_LABELS,
                clearCacheViewIds = baseCacheViewIds,
            )
        }
    }

    fun normalize(raw: String?): String = raw
        .orEmpty()
        .replace('\u00A0', ' ')
        .trim()
        .replace(Regex("\\s+"), " ")
        .lowercase(Locale.ROOT)

    fun isDangerousLabel(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        return DANGEROUS_LABELS.any { danger -> text == danger || text.contains(danger) }
    }

    /**
     * Strictly returns true ONLY if the label clearly identifies a "Clear cache" action
     * and does NOT contain any dangerous word such as "clear data", "clear storage", or "uninstall".
     */
    fun isSafeClearCacheLabel(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        if (isDangerousLabel(text)) return false
        return COMMON_CLEAR_CACHE_LABELS.any { allowed -> text == allowed }
    }

    /**
     * Slightly looser match used inside MIUI's bottom sheet ("Clear cache" option)
     * while still strictly rejecting any dangerous phrase.
     */
    fun isSafeClearCacheMenuOption(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        if (isDangerousLabel(text)) return false
        if (
            text.contains("all data") ||
            text.contains("clear all") ||
            text.contains("and data") ||
            text.contains("& data") ||
            text.contains("and storage") ||
            text.contains("& storage")
        ) return false
        return COMMON_CLEAR_CACHE_LABELS.any { allowed -> text == allowed || text.contains(allowed) }
    }

    fun isStorageEntryLabel(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        if (isDangerousLabel(text)) return false
        return COMMON_STORAGE_ENTRY_LABELS.any { label -> text == label }
    }

    fun isMiuiClearDataTrigger(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        if (text.contains("all data") || text.contains("uninstall") || text.contains("force stop")) return false
        return MIUI_CLEAR_DATA_TRIGGER_LABELS.any { it == text }
    }

    fun isSafeCacheConfirmDialogText(dialogCombinedText: String): Boolean {
        val normalized = normalize(dialogCombinedText)
        if (normalized.isEmpty()) return false
        val mentionsDangerousScope =
            normalized.contains("all data") ||
                normalized.contains("accounts") ||
                normalized.contains("databases") ||
                normalized.contains("all app data") ||
                normalized.contains("permanently deleted") ||
                normalized.contains("uninstall")
        if (mentionsDangerousScope) return false
        return CACHE_CONFIRM_KEYWORDS.any { normalized.contains(it) }
    }

    fun isPositiveConfirmLabel(raw: String?): Boolean {
        val text = normalize(raw)
        if (text.isEmpty()) return false
        if (isDangerousLabel(text)) return false
        return POSITIVE_CONFIRM_LABELS.any { it == text }
    }

    fun isExplicitClearCacheViewId(viewId: String?): Boolean {
        if (viewId.isNullOrBlank()) return false
        val lower = viewId.lowercase(Locale.ROOT)
        return lower.contains("clear_cache") || lower.contains("clean_cache")
    }
}
