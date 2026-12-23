package com.cachesweep.cleaner.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cachesweep.cleaner.model.CleanEngineMode
import com.cachesweep.cleaner.model.CleaningSpeed
import com.cachesweep.cleaner.model.OemType
import com.cachesweep.cleaner.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.cacheSweepDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cachesweep_preferences",
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WHITELISTED_PACKAGES = stringSetPreferencesKey("whitelisted_packages")
        val INCLUDE_SYSTEM_APPS = booleanPreferencesKey("include_system_apps")
        val MIN_CACHE_THRESHOLD = longPreferencesKey("min_cache_threshold_bytes")
        val OEM_OVERRIDE = stringPreferencesKey("oem_override")
        val CLEANING_SPEED = stringPreferencesKey("cleaning_speed")
        val CLEAN_ENGINE_MODE = stringPreferencesKey("clean_engine_mode")
        val LAST_CLEANED_AT = longPreferencesKey("last_cleaned_at_millis")
        val LAST_FREED_BYTES = longPreferencesKey("last_freed_bytes")
        val TOTAL_FREED_ALL_TIME = longPreferencesKey("total_freed_all_time_bytes")
    }

    val preferences: Flow<UserPreferences> = context.cacheSweepDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            val oem = runCatching {
                OemType.valueOf(prefs[Keys.OEM_OVERRIDE] ?: OemType.AUTO.name)
            }.getOrDefault(OemType.AUTO)
            val speed = runCatching {
                CleaningSpeed.valueOf(prefs[Keys.CLEANING_SPEED] ?: CleaningSpeed.BALANCED.name)
            }.getOrDefault(CleaningSpeed.BALANCED)
            val engine = runCatching {
                CleanEngineMode.valueOf(prefs[Keys.CLEAN_ENGINE_MODE] ?: CleanEngineMode.AUTO_PREFER_SHIZUKU.name)
            }.getOrDefault(CleanEngineMode.AUTO_PREFER_SHIZUKU)

            UserPreferences(
                whitelistedPackages = prefs[Keys.WHITELISTED_PACKAGES] ?: emptySet(),
                includeSystemApps = prefs[Keys.INCLUDE_SYSTEM_APPS] ?: false,
                minCacheThresholdBytes = prefs[Keys.MIN_CACHE_THRESHOLD] ?: (1024L * 1024L),
                oemOverride = oem,
                cleaningSpeed = speed,
                cleanEngineMode = engine,
                lastCleanedAtMillis = prefs[Keys.LAST_CLEANED_AT] ?: 0L,
                lastFreedBytes = prefs[Keys.LAST_FREED_BYTES] ?: 0L,
                totalFreedAllTimeBytes = prefs[Keys.TOTAL_FREED_ALL_TIME] ?: 0L,
            )
        }

    suspend fun toggleWhitelist(packageName: String) {
        context.cacheSweepDataStore.edit { prefs ->
            val current = (prefs[Keys.WHITELISTED_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.WHITELISTED_PACKAGES] = current
        }
    }

    suspend fun setIncludeSystemApps(include: Boolean) {
        context.cacheSweepDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_SYSTEM_APPS] = include
        }
    }

    suspend fun setMinCacheThresholdBytes(bytes: Long) {
        context.cacheSweepDataStore.edit { prefs ->
            prefs[Keys.MIN_CACHE_THRESHOLD] = bytes.coerceAtLeast(0L)
        }
    }

    suspend fun setOemOverride(oemType: OemType) {
        context.cacheSweepDataStore.edit { prefs ->
            prefs[Keys.OEM_OVERRIDE] = oemType.name
        }
    }

    suspend fun setCleaningSpeed(speed: CleaningSpeed) {
        context.cacheSweepDataStore.edit { prefs ->
            prefs[Keys.CLEANING_SPEED] = speed.name
        }
    }

    suspend fun setCleanEngineMode(mode: CleanEngineMode) {
        context.cacheSweepDataStore.edit { prefs ->
            prefs[Keys.CLEAN_ENGINE_MODE] = mode.name
        }
    }

    suspend fun recordCleaningRun(freedBytes: Long, timestampMillis: Long = System.currentTimeMillis()) {
        context.cacheSweepDataStore.edit { prefs ->
            val previousTotal = prefs[Keys.TOTAL_FREED_ALL_TIME] ?: 0L
            prefs[Keys.LAST_CLEANED_AT] = timestampMillis
            prefs[Keys.LAST_FREED_BYTES] = freedBytes.coerceAtLeast(0L)
            prefs[Keys.TOTAL_FREED_ALL_TIME] = previousTotal + freedBytes.coerceAtLeast(0L)
        }
    }
}
