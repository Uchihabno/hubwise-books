package com.hubwise.books.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.local.AppDatabase
import androidx.work.WorkManager
import com.hubwise.books.importer.ImportProcessor
import com.hubwise.books.importer.ImportStarter
import com.hubwise.books.importer.TextStore
import com.hubwise.books.narration.AssetVoiceSource
import com.hubwise.books.narration.Narrator
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.narration.NarratorPlayer
import com.hubwise.books.narration.SleepTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import com.hubwise.books.data.ListeningLog
import com.hubwise.books.data.PronunciationRepository
import com.hubwise.books.domain.Pronouncer
import kotlinx.coroutines.flow.stateIn
import com.hubwise.books.narration.VoiceInstaller
import java.io.File

/*
 * Injeção de dependências manual (decisão E2).
 * O AppContainer cria UMA vez cada peça (banco, repositórios) e
 * entrega para quem precisa. É o que o Hilt faria "por mágica";
 * aqui fica explícito e fácil de seguir.
 */

private val Context.dataStore by preferencesDataStore(name = "hubwise_prefs")

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.create(appContext) }

    val prefsRepository: PrefsRepository by lazy { PrefsRepository(appContext.dataStore) }

    /** texto dos capítulos importados, em arquivos privados do app */
    val textStore: TextStore by lazy { TextStore(appContext.filesDir) }

    init {
        com.hubwise.books.ui.components.Covers.store = textStore
    }

    /** BUG-02: converte as posições salvas para a divisão nova de trechos (uma vez só) */
    fun migratePositions() {
        appScope.launch { runCatching { com.hubwise.books.narration.PositionMigration.run(prefsRepository, bookRepository, textStore) } }
        appScope.launch { runCatching { com.hubwise.books.narration.ShelfMigration.run(prefsRepository, bookRepository) } }
    }

    val bookRepository: BookRepository by lazy { BookRepository(database.bookDao(), prefsRepository, textStore, demoBooks = emptyList()) }

    // ---- A3 · importação ----
    private val workManager: WorkManager by lazy { WorkManager.getInstance(appContext) }

    val importProcessor: ImportProcessor by lazy { ImportProcessor(
            bookRepository, textStore,
            // MEL-03: só fala com o narrador se ele já existe (não liga a voz à toa)
            releaseBook = { if (narratorLazy.isInitialized()) narrator.release(it) },
            unblockBook = { if (narratorLazy.isInitialized()) narrator.unblock(it) },
        )
    }

    val importStarter: ImportStarter by lazy { ImportStarter(appContext, workManager) }

    // ---- A4b · voz gerada no celular (Piper faber, embutida no APK) ----
    val voiceInstaller: VoiceInstaller by lazy {
        VoiceInstaller(
            source = AssetVoiceSource(appContext.assets, "vozes/${Narrator.VOICE_DIR}"),
            dir = File(appContext.filesDir, "vozes/${Narrator.VOICE_DIR}"),
            version = Narrator.VOICE_VERSION,
            sizeMb = Narrator.VOICE_SIZE_MB,
        )
    }
    // ---- A7 · dicionário de pronúncia e tempo ouvido ----
    val pronunciationRepository: PronunciationRepository by lazy { PronunciationRepository(database.pronunciationDao()) }
    val listeningLog: ListeningLog by lazy { ListeningLog(database.listeningDao(), appScope) }
    /** o dicionário pronto para usar, sempre atualizado (vale na hora, inclusive com o livro tocando) */
    private val pronouncer: StateFlow<Pronouncer> by lazy {
        pronunciationRepository.rules.map { Pronouncer(it) }.stateIn(appScope, SharingStarted.Eagerly, Pronouncer.NONE)
    }

    private val narratorLazy: Lazy<Narrator> = lazy {
        Narrator(
            appContext, textStore, bookRepository, voiceInstaller,
            pronouncer = { pronouncer.value },
            onListened = { listeningLog.add(it) },
            onIdle = { listeningLog.flush() },
        ).also { n ->
            // dicionário mudou com o livro tocando: a palavra nova vale já (H1.3)
            appScope.launch { pronouncer.drop(1).collect { n.dictionaryChanged() } }
        }
    }

    val narrator: Narrator by narratorLazy

    // ---- A5 · player real (serviço de mídia, timer) ----
    /** escopo do app inteiro: vive enquanto o processo vive (a tela pode fechar) */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** livro carregado no player (o mesmo da aba Player), visto também pelo serviço de mídia */
    val playerBook: StateFlow<Book?> by lazy {
        combine(bookRepository.books, prefsRepository.prefs) { list, p ->
            list.firstOrNull { it.id == p.playerBookId && it.status == BookStatus.READY }
        }.stateIn(appScope, SharingStarted.Eagerly, null)
    }

    val sleepTimer: SleepTimer by lazy {
        SleepTimer(appScope, onExpire = { narrator.pause() }, setChapterEnd = { narrator.pauseAtChapterEnd = it }).also { t ->
            narrator.onChapterEndPause = { t.chapterEndReached() }
        }
    }

    /** o "Player" que o Android enxerga (notificação, fone, tela de bloqueio) */
    /** beta6: segundos de voltar/avançar, sempre à mão para a sessão de mídia (fone, notificação) */
    private val skipSec: StateFlow<Int> by lazy {
        prefsRepository.prefs.map { it.skipSec }.stateIn(appScope, SharingStarted.Eagerly, com.hubwise.books.domain.DEFAULT_SKIP)
    }
    val mediaPlayer: NarratorPlayer by lazy {
        NarratorPlayer(narrator, playerBook, appScope) { skipSec.value }.also { p ->
            // trocar o tempo no Perfil já atualiza o que o fone e a notificação anunciam
            appScope.launch(kotlinx.coroutines.Dispatchers.Main) { skipSec.collect { p.refresh() } }
        }
    }
}
