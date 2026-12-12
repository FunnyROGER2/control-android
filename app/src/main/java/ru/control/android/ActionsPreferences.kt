package ru.control.android

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "control_prefs")

data class ControlSettings(
    val baseUrl: String,
    /** null = default (all actions); empty = none; otherwise explicit ids. */
    val appEnabled: Set<String>?,
    val widgetEnabled: Set<String>?,
) {
    fun appActions(): List<ControlAction> =
        ControlAction.entries.filter { it.id in resolve(appEnabled) }

    fun widgetActions(): List<ControlAction> =
        ControlAction.entries.filter { it.id in resolve(widgetEnabled) }

    companion object {
        const val DEFAULT_BASE_URL = "http://192.168.1.1:8788"

        /** Missing preference → all; present empty → none. */
        fun resolve(stored: Set<String>?): Set<String> =
            stored ?: ControlAction.allIds
    }
}

class ActionsPreferences(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("base_url")
    private val appEnabledKey = stringSetPreferencesKey("app_enabled_actions")
    private val widgetEnabledKey = stringSetPreferencesKey("widget_enabled_actions")

    val settings: Flow<ControlSettings> = context.dataStore.data.map { prefs ->
        ControlSettings(
            baseUrl = prefs[baseUrlKey] ?: ControlSettings.DEFAULT_BASE_URL,
            appEnabled = if (prefs.contains(appEnabledKey)) prefs[appEnabledKey] else null,
            widgetEnabled = if (prefs.contains(widgetEnabledKey)) prefs[widgetEnabledKey] else null,
        )
    }

    suspend fun setBaseUrl(url: String) {
        context.dataStore.edit { it[baseUrlKey] = url.trim() }
    }

    suspend fun setAppEnabled(ids: Set<String>) {
        context.dataStore.edit { it[appEnabledKey] = ids }
    }

    suspend fun setWidgetEnabled(ids: Set<String>) {
        context.dataStore.edit { it[widgetEnabledKey] = ids }
    }

    suspend fun toggleApp(id: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = ControlSettings.resolve(
                if (prefs.contains(appEnabledKey)) prefs[appEnabledKey] else null,
            ).toMutableSet()
            if (enabled) current.add(id) else current.remove(id)
            prefs[appEnabledKey] = current
        }
    }

    suspend fun toggleWidget(id: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = ControlSettings.resolve(
                if (prefs.contains(widgetEnabledKey)) prefs[widgetEnabledKey] else null,
            ).toMutableSet()
            if (enabled) current.add(id) else current.remove(id)
            prefs[widgetEnabledKey] = current
        }
    }

    suspend fun enableAllApp() {
        setAppEnabled(ControlAction.allIds)
    }

    suspend fun enableAllWidget() {
        setWidgetEnabled(ControlAction.allIds)
    }

    /** Reset to factory default (all visible). */
    suspend fun resetAppToDefault() {
        context.dataStore.edit { it.remove(appEnabledKey) }
    }

    suspend fun resetWidgetToDefault() {
        context.dataStore.edit { it.remove(widgetEnabledKey) }
    }
}
