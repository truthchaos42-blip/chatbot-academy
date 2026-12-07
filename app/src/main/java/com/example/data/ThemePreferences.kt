package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chatbot_academy_theme_prefs"
)

class ThemePreferences(private val appContext: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")

    fun observeThemeMode(systemDarkDefault: Boolean): Flow<AppThemeMode> =
        appContext.themeDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(androidx.datastore.preferences.core.emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val stored = prefs[themeModeKey]
                if (stored != null) {
                    AppThemeMode.fromWire(stored)
                } else if (systemDarkDefault) {
                    AppThemeMode.DARK
                } else {
                    AppThemeMode.LIGHT
                }
            }

    suspend fun setThemeMode(mode: AppThemeMode) {
        appContext.themeDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.wireValue
        }
    }
}
