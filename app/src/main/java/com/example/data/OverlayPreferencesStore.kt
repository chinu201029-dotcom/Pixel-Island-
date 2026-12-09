package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DockCorner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.overlayPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "obsidian_island_prefs"
)

data class StoredOverlayPreferences(
    val dockCorner: DockCorner = DockCorner.TOP_RIGHT,
    val edgeInsetDp: Float = 0f,
    val isLockCompanionEnabled: Boolean = true,
    val isLiveBridgeEnabled: Boolean = true
)

class OverlayPreferencesStore(private val context: Context) {

    private object Keys {
        val DOCK_CORNER = stringPreferencesKey("dock_corner")
        val EDGE_INSET_DP = floatPreferencesKey("edge_inset_dp")
        val LOCK_COMPANION_ENABLED = booleanPreferencesKey("lock_companion_enabled")
        val LIVE_BRIDGE_ENABLED = booleanPreferencesKey("live_bridge_enabled")
    }

    val preferencesFlow: Flow<StoredOverlayPreferences> =
        context.overlayPrefsDataStore.data.map { prefs ->
            StoredOverlayPreferences(
                dockCorner = DockCorner.fromKey(prefs[Keys.DOCK_CORNER]),
                edgeInsetDp = (prefs[Keys.EDGE_INSET_DP] ?: 0f).coerceIn(0f, 20f),
                isLockCompanionEnabled = prefs[Keys.LOCK_COMPANION_ENABLED] ?: true,
                isLiveBridgeEnabled = prefs[Keys.LIVE_BRIDGE_ENABLED] ?: true
            )
        }

    suspend fun saveDockCorner(corner: DockCorner) {
        context.overlayPrefsDataStore.edit { it[Keys.DOCK_CORNER] = corner.name }
    }

    suspend fun saveEdgeInset(insetDp: Float) {
        context.overlayPrefsDataStore.edit { it[Keys.EDGE_INSET_DP] = insetDp.coerceIn(0f, 20f) }
    }

    suspend fun saveLockCompanionEnabled(enabled: Boolean) {
        context.overlayPrefsDataStore.edit { it[Keys.LOCK_COMPANION_ENABLED] = enabled }
    }

    suspend fun saveLiveBridgeEnabled(enabled: Boolean) {
        context.overlayPrefsDataStore.edit { it[Keys.LIVE_BRIDGE_ENABLED] = enabled }
    }
}
