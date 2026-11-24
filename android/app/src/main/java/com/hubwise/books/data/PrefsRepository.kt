package com.hubwise.books.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { DARK, LIGHT }

/** Preferências que as telas usam no A1. Novas entram nos próximos incrementos. */
data class AppPrefs(val theme: ThemeMode, val onboardingDone: Boolean)

/*
 * Preferências pequenas (tema, "apresentação concluída"), guardadas
 * no DataStore — o equivalente às prefs do localStorage do protótipo.
 * Gravar é assíncrono e seguro: não trava a tela.
 */
class PrefsRepository(private val store: DataStore<Preferences>) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val demoSeeded = booleanPreferencesKey("demo_seeded")
    }

    // arquivo corrompido não derruba o app: volta aos padrões
    private val safeData: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val prefs: Flow<AppPrefs> = safeData.map { p ->
        AppPrefs(
            // valor desconhecido volta ao padrão (escuro)
            theme = ThemeMode.entries.firstOrNull { it.name == p[Keys.theme] } ?: ThemeMode.DARK,
            onboardingDone = p[Keys.onboardingDone] ?: false,
        )
    }

    suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setOnboardingDone() {
        store.edit { it[Keys.onboardingDone] = true }
    }

    suspend fun isDemoSeeded(): Boolean = safeData.first()[Keys.demoSeeded] ?: false

    suspend fun setDemoSeeded() {
        store.edit { it[Keys.demoSeeded] = true }
    }
}
