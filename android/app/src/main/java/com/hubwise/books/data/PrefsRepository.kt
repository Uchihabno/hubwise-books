package com.hubwise.books.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.hubwise.books.domain.SPEEDS
import com.hubwise.books.domain.stepSpeed
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.Voices
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hubwise.books.domain.LibraryFilter
import com.hubwise.books.domain.LibrarySort
import com.hubwise.books.domain.LibraryView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { DARK, LIGHT }

/** Preferências que as telas usam. Novas entram nos próximos incrementos. */
data class AppPrefs(
    val theme: ThemeMode,
    val onboardingDone: Boolean,
    val libraryView: LibraryView = LibraryView.GRID,
    val librarySort: LibrarySort = LibrarySort.RECENT,
    val libraryFilter: LibraryFilter = LibraryFilter.All,
    /** livro carregado no player (null = nenhum) */
    val playerBookId: String? = null,
    /** voz e velocidade com que a tela Narração abre para um livro novo */
    val defaultVoice: VoiceId = Voices.DEFAULT,
    val defaultSpeed: Float = 1f,
    /** A6: o Player mostra o texto do capítulo (em vez da capa) */
    val playerShowsText: Boolean = false,
    /** A6: tamanho da letra do texto: 0 (A−), 1 (A) ou 2 (A+) */
    val textSize: Int = 1,
    /** MEL-06: como a pessoa quer ser chamada ("" = não disse; o Início mostra só "Olá!") */
    val userName: String = "",
    /** beta6: segundos dos botões de voltar e avançar (5, 10, 15 ou 30) */
    val skipSec: Int = com.hubwise.books.domain.DEFAULT_SKIP,
)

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
        val libraryView = stringPreferencesKey("library_view")
        val librarySort = stringPreferencesKey("library_sort")
        val libraryFilter = stringPreferencesKey("library_filter")
        val playerBookId = stringPreferencesKey("player_book_id")
        val defaultVoice = stringPreferencesKey("default_voice")
        val defaultSpeed = floatPreferencesKey("default_speed")
        val skipSec = intPreferencesKey("skip_sec")
        val playerShowsText = booleanPreferencesKey("player_shows_text")
        val splitV2 = booleanPreferencesKey("posicoes_trechos_v2")
        val textSize = intPreferencesKey("text_size")
        val userName = stringPreferencesKey("user_name")
        val wantMerged = booleanPreferencesKey("quero_ler_na_fila")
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
            libraryView = LibraryView.entries.firstOrNull { it.name == p[Keys.libraryView] } ?: LibraryView.GRID,
            librarySort = LibrarySort.entries.firstOrNull { it.name == p[Keys.librarySort] } ?: LibrarySort.RECENT,
            libraryFilter = LibraryFilter.fromKey(p[Keys.libraryFilter]),
            playerBookId = p[Keys.playerBookId],
            defaultVoice = Voices.usable(VoiceId.entries.firstOrNull { it.name == p[Keys.defaultVoice] }),
            // velocidade fora da lista (dado estranho) volta para 1.0x
            defaultSpeed = p[Keys.defaultSpeed]?.takeIf { it in SPEEDS } ?: 1f,
            playerShowsText = p[Keys.playerShowsText] ?: false,
            textSize = (p[Keys.textSize] ?: 1).coerceIn(0, 2),
            userName = cleanName(p[Keys.userName]),
            skipSec = p[Keys.skipSec]?.takeIf { it in com.hubwise.books.domain.SKIP_OPTIONS } ?: com.hubwise.books.domain.DEFAULT_SKIP,
        )
    }

    suspend fun setDefaultNarration(voice: VoiceId, speed: Float) {
        store.edit {
            it[Keys.defaultVoice] = voice.name
            it[Keys.defaultSpeed] = speed
        }
    }

    suspend fun setDefaultVoice(voice: VoiceId) {
        store.edit { it[Keys.defaultVoice] = voice.name }
    }

    /**
     * Sobe/desce a velocidade padrão lendo e gravando de uma vez só:
     * dois toques rápidos em "+" dão +2 passos (não se perdem).
     */
    suspend fun stepDefaultSpeed(delta: Int) {
        store.edit {
            val current = it[Keys.defaultSpeed]?.takeIf { s -> s in SPEEDS } ?: 1f
            it[Keys.defaultSpeed] = stepSpeed(current, delta)
        }
    }

    /** voz e velocidade padrão, lidas agora (para livros novos) */
    suspend fun narrationDefaults(): Pair<VoiceId, Float> = prefs.first().let { it.defaultVoice to it.defaultSpeed }

    /** BUG-02: as posições salvas já foram convertidas para a divisão nova de trechos? */
    suspend fun splitV2Done(): Boolean = store.data.first()[Keys.splitV2] == true

    suspend fun setSplitV2Done() {
        store.edit { it[Keys.splitV2] = true }
    }

    /** MEL-05: os livros de "Quero ler" já foram para "Na fila"? */
    suspend fun wantMerged(): Boolean = store.data.first()[Keys.wantMerged] == true

    suspend fun setWantMerged() {
        store.edit { it[Keys.wantMerged] = true }
    }

    /** MEL-06: nome para a saudação; vazio apaga */
    suspend fun setUserName(name: String) {
        val clean = cleanName(name)
        store.edit { if (clean.isEmpty()) it.remove(Keys.userName) else it[Keys.userName] = clean }
    }

    suspend fun setSkipSec(sec: Int) {
        if (sec !in com.hubwise.books.domain.SKIP_OPTIONS) return
        store.edit { it[Keys.skipSec] = sec }
    }

    suspend fun setPlayerShowsText(on: Boolean) {
        store.edit { it[Keys.playerShowsText] = on }
    }

    suspend fun setTextSize(size: Int) {
        store.edit { it[Keys.textSize] = size.coerceIn(0, 2) }
    }

    suspend fun setLibraryView(v: LibraryView) {
        store.edit { it[Keys.libraryView] = v.name }
    }

    suspend fun setLibrarySort(s: LibrarySort) {
        store.edit { it[Keys.librarySort] = s.name }
    }

    suspend fun setLibraryFilter(f: LibraryFilter) {
        store.edit { it[Keys.libraryFilter] = f.key }
    }

    suspend fun playerBookId(): String? = safeData.first()[Keys.playerBookId]

    suspend fun setPlayerBook(id: String?) {
        store.edit { if (id == null) it.remove(Keys.playerBookId) else it[Keys.playerBookId] = id }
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

/** MEL-06: nome sem espaços sobrando, uma linha só, no máximo 30 letras */
const val MAX_NAME = 30

fun cleanName(raw: String?): String =
    raw.orEmpty().replace(Regex("\\s+"), " ").trim().take(MAX_NAME).trim()
