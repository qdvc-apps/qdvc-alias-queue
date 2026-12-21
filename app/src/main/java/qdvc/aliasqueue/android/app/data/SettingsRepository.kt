package qdvc.aliasqueue.android.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { AUTOMATIC, LIGHT, DARK }

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** DataStore-backed preferences (spec B9). The alias list itself lives in [AliasRepository]. */
class SettingsRepository(context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIGHT_THEME = stringPreferencesKey("light_theme")
        val DARK_THEME = stringPreferencesKey("dark_theme")
        val NEXT_COUNT = intPreferencesKey("next_count")
        val LOW_STOCK_AT = intPreferencesKey("low_stock_at")
    }

    private val store = context.applicationContext.settingsStore

    // A failed read falls back to defaults rather than crashing the app.
    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val themeMode: Flow<ThemeMode> = prefs.map { p ->
        when (p[Keys.THEME_MODE]) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.AUTOMATIC
        }
    }

    val lightThemeId: Flow<String?> = prefs.map { it[Keys.LIGHT_THEME] }
    val darkThemeId: Flow<String?> = prefs.map { it[Keys.DARK_THEME] }

    /** How many aliases the Next tab shows. */
    val nextCount: Flow<Int> = prefs.map {
        (it[Keys.NEXT_COUNT] ?: DEFAULT_NEXT_COUNT).coerceIn(MIN_NEXT_COUNT, MAX_NEXT_COUNT)
    }

    /** Warn when this many or fewer aliases are left; 0 turns the warning off. */
    val lowStockAt: Flow<Int> = prefs.map {
        (it[Keys.LOW_STOCK_AT] ?: DEFAULT_LOW_STOCK_AT).coerceIn(MIN_LOW_STOCK_AT, MAX_LOW_STOCK_AT)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLightTheme(id: String) {
        store.edit { it[Keys.LIGHT_THEME] = id }
    }

    suspend fun setDarkTheme(id: String) {
        store.edit { it[Keys.DARK_THEME] = id }
    }

    suspend fun setNextCount(n: Int) {
        store.edit { it[Keys.NEXT_COUNT] = n.coerceIn(MIN_NEXT_COUNT, MAX_NEXT_COUNT) }
    }

    suspend fun setLowStockAt(n: Int) {
        store.edit { it[Keys.LOW_STOCK_AT] = n.coerceIn(MIN_LOW_STOCK_AT, MAX_LOW_STOCK_AT) }
    }

    companion object {
        const val DEFAULT_NEXT_COUNT = 3
        const val MIN_NEXT_COUNT = 1
        const val MAX_NEXT_COUNT = 6
        const val DEFAULT_LOW_STOCK_AT = 4
        const val MIN_LOW_STOCK_AT = 0
        const val MAX_LOW_STOCK_AT = 20
    }
}
