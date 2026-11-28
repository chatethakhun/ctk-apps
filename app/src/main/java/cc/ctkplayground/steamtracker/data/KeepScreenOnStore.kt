package cc.ctkplayground.steamtracker.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.keepScreenOnDataStore by preferencesDataStore(name = "steam_tracker_display")

/** Device-local preference: keep the screen awake while the app is in the foreground. */
class KeepScreenOnStore(private val context: Context) {
    private val key = booleanPreferencesKey("keep_screen_on")

    val enabledFlow: Flow<Boolean> =
        context.keepScreenOnDataStore.data.map { it[key] ?: false }

    suspend fun isEnabled(): Boolean = enabledFlow.first()

    suspend fun setEnabled(enabled: Boolean) {
        context.keepScreenOnDataStore.edit { it[key] = enabled }
    }
}
