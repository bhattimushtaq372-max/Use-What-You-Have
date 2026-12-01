package com.dreamedge.usewhatyouhave.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uwyh_prefs")

/**
 * The only preference store in the app. Backed by DataStore, kept out of cloud backup by
 * `data_extraction_rules.xml`, and wiped wholesale by "Reset everything".
 */
internal class UwyhPreferences(context: Context) {

    private val store = context.applicationContext.dataStore

    /** A corrupt file must never crash the app — fall back to defaults and carry on. */
    val data: Flow<Preferences> = store.data.catch { cause ->
        if (cause is IOException) emit(emptyPreferences()) else throw cause
    }

    fun <T> flowOf(key: Preferences.Key<T>, default: T): Flow<T> =
        data.map { it[key] ?: default }

    suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val LANGUAGE_NAME = stringPreferencesKey("language_name")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val LANGUAGE_CHOSEN = booleanPreferencesKey("language_chosen")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NOTIFICATION_RATIONALE_SHOWN = booleanPreferencesKey("notification_rationale_shown")

        val CURRENCY = stringPreferencesKey("currency")
        val UNITS = stringPreferencesKey("units")

        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE_OF_DAY = intPreferencesKey("reminder_minute_of_day")

        val ZERO_BUY_ENABLED = booleanPreferencesKey("zero_buy_enabled")

        /**
         * Combine's current picks, newline-separated so order survives. A DataStore
         * `stringSetPreferencesKey` would lose it, and the design numbers each tile.
         */
        val COMBINE_SELECTION = stringPreferencesKey("combine_selection")

        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val MAKER_SINCE = longPreferencesKey("maker_since")

        val SEED_VERSION = intPreferencesKey("seed_version")
    }

    object Defaults {
        const val LANGUAGE_CODE = "en"
        const val LANGUAGE_NAME = "English"

        /** The design opens on the dark theme. */
        val THEME_MODE = com.dreamedge.usewhatyouhave.domain.model.ThemeMode.DARK

        const val CURRENCY = "INR"
        const val UNITS = "METRIC"

        /** 18:00 local. */
        const val REMINDER_MINUTE_OF_DAY = 18 * 60

        const val DISPLAY_NAME = "Maker"
        const val SEED_VERSION = 0
    }
}
