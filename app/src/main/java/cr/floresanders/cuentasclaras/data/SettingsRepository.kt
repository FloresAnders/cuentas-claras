package cr.floresanders.cuentasclaras.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.ajustesDataStore by preferencesDataStore(name = "ajustes")

/** Preferencias locales: tema, moneda principal y tipo de cambio. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val mainCurrency = stringPreferencesKey("main_currency")
        val crcPerUsd = doublePreferencesKey("crc_per_usd")
    }

    val settings: Flow<AppSettings> = context.ajustesDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> prefs.toSettings() }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.ajustesDataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun setMainCurrency(currency: Currency) {
        context.ajustesDataStore.edit { it[Keys.mainCurrency] = currency.name }
    }

    suspend fun setCrcPerUsd(rate: Double) {
        context.ajustesDataStore.edit { it[Keys.crcPerUsd] = rate }
    }

    private fun Preferences.toSettings(): AppSettings {
        val mode = this[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val currency = this[Keys.mainCurrency]?.let { runCatching { Currency.valueOf(it) }.getOrNull() }
            ?: Currency.CRC
        val rate = this[Keys.crcPerUsd]?.takeIf { it > 0.0 } ?: 510.0
        return AppSettings(themeMode = mode, mainCurrency = currency, crcPerUsd = rate)
    }
}
