package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CutoutCalibration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.overlayPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_island_prefs_v2"
)

data class StoredOverlayPreferences(
    val calibration: CutoutCalibration = CutoutCalibration(),
    val isLockCompanionEnabled: Boolean = true,
    val isLiveBridgeEnabled: Boolean = true
)

class OverlayPreferencesStore(private val context: Context) {

    private object Keys {
        val OFFSET_Y_DP = floatPreferencesKey("cutout_offset_y_dp")
        val OFFSET_X_DP = floatPreferencesKey("cutout_offset_x_dp")
        val COMPACT_WIDTH_DP = floatPreferencesKey("cutout_compact_width_dp")
        val COMPACT_HEIGHT_DP = floatPreferencesKey("cutout_compact_height_dp")
        val LOCK_COMPANION_ENABLED = booleanPreferencesKey("lock_companion_enabled")
        val LIVE_BRIDGE_ENABLED = booleanPreferencesKey("live_bridge_enabled")
    }

    val preferencesFlow: Flow<StoredOverlayPreferences> =
        context.overlayPrefsDataStore.data.map { prefs ->
            StoredOverlayPreferences(
                calibration = CutoutCalibration(
                    offsetYDp = (prefs[Keys.OFFSET_Y_DP] ?: 8f).coerceIn(0f, 36f),
                    offsetXDp = (prefs[Keys.OFFSET_X_DP] ?: 0f).coerceIn(-24f, 24f),
                    compactWidthDp = (prefs[Keys.COMPACT_WIDTH_DP] ?: 136f).coerceIn(112f, 176f),
                    compactHeightDp = (prefs[Keys.COMPACT_HEIGHT_DP] ?: 36f).coerceIn(30f, 44f)
                ),
                isLockCompanionEnabled = prefs[Keys.LOCK_COMPANION_ENABLED] ?: true,
                isLiveBridgeEnabled = prefs[Keys.LIVE_BRIDGE_ENABLED] ?: true
            )
        }

    suspend fun saveCalibration(calibration: CutoutCalibration) {
        context.overlayPrefsDataStore.edit {
            it[Keys.OFFSET_Y_DP] = calibration.offsetYDp.coerceIn(0f, 36f)
            it[Keys.OFFSET_X_DP] = calibration.offsetXDp.coerceIn(-24f, 24f)
            it[Keys.COMPACT_WIDTH_DP] = calibration.compactWidthDp.coerceIn(112f, 176f)
            it[Keys.COMPACT_HEIGHT_DP] = calibration.compactHeightDp.coerceIn(30f, 44f)
        }
    }

    suspend fun saveLockCompanionEnabled(enabled: Boolean) {
        context.overlayPrefsDataStore.edit { it[Keys.LOCK_COMPANION_ENABLED] = enabled }
    }

    suspend fun saveLiveBridgeEnabled(enabled: Boolean) {
        context.overlayPrefsDataStore.edit { it[Keys.LIVE_BRIDGE_ENABLED] = enabled }
    }
}
