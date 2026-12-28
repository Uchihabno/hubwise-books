package com.hubwise.books.ui

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hubwise.books.HubWiseApp
import com.hubwise.books.data.AppPrefs
import com.hubwise.books.data.BookRepository
import com.hubwise.books.data.PrefsRepository
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.DiscoverItem
import com.hubwise.books.domain.LibraryFilter
import com.hubwise.books.domain.LibrarySort
import com.hubwise.books.domain.LibraryView
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.formatSpeed
import com.hubwise.books.domain.continueListening
import com.hubwise.books.domain.loadedForListening
import com.hubwise.books.domain.restarted
import com.hubwise.books.domain.toBook
import android.net.Uri
import androidx.work.WorkInfo
import com.hubwise.books.importer.ImportErrorKind
import com.hubwise.books.importer.ImportStarter
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * ViewModel do app: guarda o estado que as telas mostram e recebe as
 * ações delas. As telas nunca falam com o banco direto (decisão da
 * arquitetura) — pedem aqui. Equivale ao Context + reducer do protótipo.
 */
class AppViewModel(
    private val prefsRepo: PrefsRepository,
    private val bookRepo: BookRepository,
    /** relógio injetável: os testes usam uma hora fixa */
    private val now: () -> Long = System::currentTimeMillis,
    /** importação de arquivos (A3); null nos testes que não importam */
    private val importer: ImportStarter? = null,
    /** narração ao vivo (prévia do A4b); null nos testes, que não têm o motor de voz */
    private val narrator: com.hubwise.books.narration.Narrator? = null,
    /** A5: timer de desligamento; null nos testes que não usam */
    private val sleepTimer: com.hubwise.books.narration.SleepTimer? = null,
    /** A7: dicionário de pronúncia e tempo ouvido; null nos testes que não usam */
    private val pronunciations: com.hubwise.books.data.PronunciationRepository? = null,
    private val listening: com.hubwise.books.data.ListeningLog? = null,
    private val today: () -> java.time.LocalDate = java.time.LocalDate::now,
) : ViewModel() {

    // ---- A7 · dicionário de pronúncia ----
    val pronunciationItems: StateFlow<List<com.hubwise.books.data.PronunciationRepository.Item>> =
        (pronunciations?.items ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val previewing: StateFlow<com.hubwise.books.narration.Narrator.Preview> =
        narrator?.previewing ?: MutableStateFlow(com.hubwise.books.narration.Narrator.Preview.IDLE)

    /** fala o texto com a voz do app (▶ Ouvir do dicionário), na velocidade padrão */
    fun previewPronunciation(text: String) {
        narrator?.preview(text, speed = prefs.value?.defaultSpeed ?: 1f) { msg -> notify(msg) }
    }

    /** devolve true se salvou; senão avisa o motivo */
    fun savePronunciation(id: Long?, word: String, sayAs: String, onSaved: () -> Unit) {
        val repo = pronunciations ?: return
        viewModelScope.launch {
            when (repo.save(id, word, sayAs)) {
                com.hubwise.books.data.PronunciationRepository.SaveResult.SAVED -> {
                    notify("“${word.trim()}” agora soa como “${sayAs.trim()}”.")
                    onSaved()
                }
                com.hubwise.books.data.PronunciationRepository.SaveResult.EMPTY -> notify("Preencha a palavra e como ela deve soar.")
                com.hubwise.books.data.PronunciationRepository.SaveResult.DUPLICATE -> notify("“${word.trim()}” já está no dicionário.")
            }
        }
    }

    fun deletePronunciation(id: Long, word: String) {
        viewModelScope.launch {
            pronunciations?.delete(id)
            notify("“$word” saiu do dicionário.")
        }
    }

    // ---- A7 · estatísticas ----
    val stats: StateFlow<com.hubwise.books.domain.ListeningStats?> =
        combine(listening?.days ?: kotlinx.coroutines.flow.flowOf(emptyMap()), bookRepo.books) { days, list ->
            com.hubwise.books.domain.StatsRules.compute(days, list, today())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sleep: StateFlow<com.hubwise.books.narration.SleepState> =
        sleepTimer?.state ?: MutableStateFlow(com.hubwise.books.narration.SleepState())

    fun setSleep(mode: com.hubwise.books.narration.SleepMode, minutes: Int = 0) { sleepTimer?.set(mode, minutes) }

    /** A5 · −15 s / +30 s (pulos por trecho inteiro, decisão D1) */
    fun seekBy(book: Book, deltaSec: Int) { narrator?.seekBy(book, deltaSec) }

    /** A5 · barra de posição: trecho mais próximo (decisão D2) */
    fun seekToFraction(book: Book, chapterIndex: Int, fraction: Float) { narrator?.seekToFraction(book, chapterIndex, fraction) }

    /** A5 · velocidade pela folha do Player: vale para este livro, na hora */
    fun setBookSpeed(book: Book, speed: Float) {
        viewModelScope.launch {
            val updated = bookRepo.update(book.id) { it.copy(speed = speed) } ?: return@launch
            applyToReading(updated)
        }
    }

    /** UX 2.0 · voz do livro, escolhida no Player (vale na hora, como a velocidade) */
    fun setBookVoice(book: Book, voice: com.hubwise.books.domain.VoiceId) {
        val usable = com.hubwise.books.domain.Voices.usable(voice)
        if (usable != voice) {
            notify("A voz ${voice.label} ainda não está disponível.")
            return
        }
        if (usable == book.voice) return
        viewModelScope.launch {
            val updated = bookRepo.update(book.id) { it.copy(voice = usable) } ?: return@launch
            applyToReading(updated)
        }
    }

    /** tocando: continua do mesmo trecho com a escolha nova; pausado: não volta a tocar sozinho */
    private fun applyToReading(updated: Book) {
        when (phaseOf(updated.id)) {
            com.hubwise.books.narration.NarratorPhase.PLAYING,
            com.hubwise.books.narration.NarratorPhase.PREPARING -> narrator?.play(updated)
            com.hubwise.books.narration.NarratorPhase.PAUSED -> narrator?.stop()
            else -> Unit
        }
    }

    val narration: StateFlow<com.hubwise.books.narration.NarratorState> =
        narrator?.state ?: MutableStateFlow(com.hubwise.books.narration.NarratorState())

    // ---- A6 · texto sincronizado ----
    fun setPlayerShowsText(on: Boolean) { viewModelScope.launch { prefsRepo.setPlayerShowsText(on) } }

    fun setTextSize(size: Int) { viewModelScope.launch { prefsRepo.setTextSize(size) } }

    fun seekToSentence(book: Book, chapter: Int, sentence: Int) { narrator?.seekToSentence(book, chapter, sentence) }

    /** trechos do capítulo (lê arquivo: chamar fora da thread principal) */
    fun chapterSegments(bookId: String, chapter: Int): List<com.hubwise.books.narration.Segment> = narrator?.chapterSegments(bookId, chapter).orEmpty()

    /** posição real do áudio (A5: barra do Player) */
    fun heard(): com.hubwise.books.narration.Narrator.Heard? = narrator?.heard()

    /** beta6 · fração do capítulo pelo tamanho dos trechos (para a barra andar por igual) */
    fun chapterFraction(bookId: String, chapter: Int, sentence: Int, within: Float): Float? =
        narrator?.chapterFraction(bookId, chapter, sentence, within)

    fun canNarrate(book: Book): Boolean = narrator?.hasText(book) == true

    /** continua de onde parou (capítulo e trecho salvos) */
    fun playNarration(book: Book) { narrator?.play(book) }

    /** começa um capítulo do início (◀ ▶) */
    fun playChapter(book: Book, chapterIndex: Int) { narrator?.playChapter(book, chapterIndex) }

    /** "Ouvir de novo": zera o progresso e lê desde o começo */
    fun listenAgain(book: Book) {
        viewModelScope.launch {
            val fresh = bookRepo.update(book.id) { it.restarted() } ?: return@launch
            narrator?.play(fresh)
        }
    }

    private fun phaseOf(id: String) = narration.value.takeIf { it.bookId == id }?.phase

    fun pauseNarration() { narrator?.pause() }

    fun resumeNarration() { narrator?.resume() }

    fun stopNarration() { narrator?.stop() }

    /** null enquanto as preferências ainda estão sendo lidas (a splash do sistema espera) */
    val prefs: StateFlow<AppPrefs?> = prefsRepo.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** null enquanto a biblioteca ainda está carregando */
    val books: StateFlow<List<Book>?> = bookRepo.books.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** derivado da mesma lista (não pisca "vazio" antes de carregar); null = carregando */
    val continueListening: StateFlow<List<Book>?> =
        books.map { list -> list?.let(::continueListening) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Livro carregado no player — só se existir e tiver narração pronta */
    val playerBook: StateFlow<Book?> =
        combine(books, prefs) { list, p ->
            val id = p?.playerBookId
            list?.firstOrNull { it.id == id && it.status == BookStatus.READY }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Avisos curtos para a tela (snackbar). Cada aviso aparece uma vez. */
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun notify(message: String) {
        _messages.trySend(message)
    }

    init {
        viewModelScope.launch { bookRepo.seedDemoIfNeeded() }
    }
    // Obs.: na 1ª abertura a lista chega vazia por um instante antes da semeadura;
    // a semeadura leva milissegundos e acontece durante a abertura animada (2,4 s).

    private fun find(id: String): Book? = books.value?.firstOrNull { it.id == id }

    fun completeOnboarding(name: String = "") {
        viewModelScope.launch {
            if (name.isNotBlank()) prefsRepo.setUserName(name)
            prefsRepo.setOnboardingDone()
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setTheme(mode) }
    }

    // ---- Biblioteca (preferências que ficam salvas) ----

    fun setLibraryView(v: LibraryView) {
        viewModelScope.launch { prefsRepo.setLibraryView(v) }
    }

    fun setLibrarySort(s: LibrarySort) {
        viewModelScope.launch { prefsRepo.setLibrarySort(s) }
    }

    fun setLibraryFilter(f: LibraryFilter) {
        viewModelScope.launch { prefsRepo.setLibraryFilter(f) }
    }

    // ---- Importação (A3) ----

    val importMimeTypes: Array<String> get() = importer?.mimeTypes ?: arrayOf("*/*")

    private val _importStarting = MutableStateFlow(false)

    /** true enquanto o arquivo escolhido está sendo copiado (a tela mostra "Abrindo o arquivo") */
    val importStarting: StateFlow<Boolean> = _importStarting

    private val _startedImport = MutableStateFlow<UUID?>(null)

    /**
     * Id da importação que acabou de começar. A tela Importar navega para
     * Processando e chama consumeStartedImport(). Fica no ViewModel (e não
     * num callback da tela) para sobreviver a girar a tela durante a cópia.
     */
    val startedImport: StateFlow<UUID?> = _startedImport

    fun consumeStartedImport() {
        _startedImport.value = null
    }

    /** Copia o arquivo escolhido e agenda a importação. */
    fun startImport(uri: Uri) {
        val imp = importer ?: return
        if (_importStarting.value) return
        _importStarting.value = true
        viewModelScope.launch {
            val id = runCatching { imp.start(uri) }.getOrNull()
            _importStarting.value = false
            if (id == null) notify("${ImportErrorKind.NOT_OPENED.title}. ${ImportErrorKind.NOT_OPENED.message}") else _startedImport.value = id
        }
    }

    fun observeImport(id: UUID): Flow<WorkInfo?> = importer?.observe(id) ?: flowOf(null)

    fun cancelImport(id: UUID) {
        importer?.cancel(id)
    }

    // ---- Ações sobre livros ----

    fun addFromDiscover(item: DiscoverItem) {
        viewModelScope.launch {
            // só avisa se entrou de verdade (dois toques rápidos não duplicam nem fecham o app)
            val (voice, speed) = bookRepo.narrationDefaults()
            if (bookRepo.add(item.toBook(now(), voice, speed))) notify("“${item.title}” está na sua biblioteca")
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            val b = bookRepo.update(id) { it.copy(favorite = !it.favorite) } ?: return@launch
            notify(if (b.favorite) "Adicionado aos favoritos" else "Removido dos favoritos")
        }
    }

    // ---- MEL-06 · nome na saudação ----
    fun setUserName(name: String) {
        viewModelScope.launch { prefsRepo.setUserName(name) }
    }

    // ---- MEL-01 · Quero ler / Na fila ----

    /** marca manual; entrar na fila põe o livro no fim dela */
    // operações da fila uma de cada vez, sempre com a lista atual do banco
    private val queueLock = kotlinx.coroutines.sync.Mutex()

    fun setShelf(id: String, shelf: com.hubwise.books.domain.Shelf) {
        viewModelScope.launch {
          queueLock.withLock {
            val all = bookRepo.books.first()
            val order = com.hubwise.books.domain.nextQueueOrder(all)
            val b = bookRepo.update(id) {
                if (shelf == com.hubwise.books.domain.Shelf.QUEUE && it.shelf != shelf) it.copy(shelf = shelf, queueOrder = order) else it.copy(shelf = shelf)
            } ?: return@launch
            notify(
                when (shelf) {
                    com.hubwise.books.domain.Shelf.QUEUE -> "“${b.title}” entrou na fila"
                    else -> "“${b.title}” ficou sem marca"
                },
            )
          }
        }
    }

    /** subir (-1) ou descer (+1) na fila */
    fun moveInQueue(id: String, delta: Int) {
        viewModelScope.launch {
            queueLock.withLock {
                val changed = com.hubwise.books.domain.moveInQueue(bookRepo.books.first(), id, delta)
                changed.forEach { nb -> bookRepo.update(nb.id) { it.copy(queueOrder = nb.queueOrder) } }
            }
        }
    }

    /** Editar: devolve false (e não salva) se título ou autor estiverem vazios. */
    fun editBook(id: String, title: String, author: String, category: Category): Boolean {
        if (find(id) == null || title.isBlank() || author.isBlank()) return false
        viewModelScope.launch {
            bookRepo.update(id) { it.copy(title = title.trim(), author = author.trim(), category = category) } ?: return@launch
            notify("Informações salvas")
        }
        return true
    }

    fun removeBook(id: String) {
        val b = find(id) ?: return
        viewModelScope.launch {
            if (narration.value.bookId == id) narrator?.stop()
            bookRepo.remove(id)
            notify("“${b.title}” foi removido")
        }
    }

    /**
     * Salva voz e velocidade escolhidas na tela Narração. Livro com texto
     * importado fica pronto para ouvir (A4b: a voz gera na hora). Se o livro
     * estiver tocando, a leitura continua do mesmo trecho já na velocidade nova.
     */

    fun setDefaultVoice(voice: VoiceId) {
        viewModelScope.launch { prefsRepo.setDefaultVoice(voice) }
    }

    fun stepDefaultSpeed(delta: Int) {
        viewModelScope.launch { prefsRepo.stepDefaultSpeed(delta) }
    }

    /** beta6 · segundos dos botões de voltar e avançar */
    fun setSkipSec(sec: Int) {
        viewModelScope.launch { prefsRepo.setSkipSec(sec) }
    }

    fun restart(id: String) {
        // a leitura em andamento gravaria a posição antiga por cima
        if (narration.value.bookId == id) narrator?.stop()
        viewModelScope.launch {
            bookRepo.update(id) { it.restarted() } ?: return@launch
            notify("Progresso reiniciado")
        }
    }

    /**
     * Ouvir: carrega o livro no player (a tela então abre a aba Player).
     * Devolve false quando o livro ainda não tem narração — nesse caso só avisa.
     */
    /** MEL-01 · "Começar" do próximo da fila: abre no Player e já começa a tocar */
    fun startNext(id: String): Boolean {
        val b = find(id) ?: return false
        if (b.status != BookStatus.READY) return false
        // A8: livro restaurado do backup sem o texto: só abre no Player (que explica como recuperar)
        if (!canNarrate(b)) return listen(id)
        if (narration.value.bookId != null && narration.value.bookId != id) narrator?.stop()
        val at = now()
        viewModelScope.launch {
            prefsRepo.setPlayerBook(id)
            val fresh = bookRepo.update(id) { it.loadedForListening(at) } ?: return@launch
            narrator?.play(fresh)
        }
        return true
    }

    fun listen(id: String, chapterIndex: Int? = null): Boolean {
        val b = find(id) ?: return false
        if (b.status != BookStatus.READY) return false // sem narração: a tela abre a Narração
        // outro livro, ou outro capítulo deste: a leitura atual para (senão continuaria falando
        // escondida, ou gravaria a posição antiga por cima da escolhida)
        val current = narration.value.bookId
        if (current != null && (current != id || chapterIndex != null)) narrator?.stop()
        val at = now()
        viewModelScope.launch {
            // o player aponta para o livro primeiro, para a aba Player já abrir com ele
            prefsRepo.setPlayerBook(id)
            bookRepo.update(id) { it.loadedForListening(at, chapterIndex) }
        }
        return true
    }

    companion object {
        /** Ensina o Android a criar este ViewModel com as peças do AppContainer. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as HubWiseApp).container
                AppViewModel(container.prefsRepository, container.bookRepository, importer = container.importStarter,
                    narrator = container.narrator, sleepTimer = container.sleepTimer,
                    pronunciations = container.pronunciationRepository, listening = container.listeningLog)
            }
        }
    }
}
