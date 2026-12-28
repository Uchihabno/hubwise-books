package com.hubwise.books.narration

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import android.util.Log
import com.hubwise.books.data.BookRepository
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.Position
import kotlinx.coroutines.delay
import com.hubwise.books.domain.Pronouncer
import com.hubwise.books.importer.TextStore
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.coroutineScope
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * A4b · narração gerada no celular com a voz Piper faber (decisão do spike A0).
 *
 * Como funciona, em duas "esteiras" que andam juntas:
 *  1. Geração (uma thread só, porque o motor não aceita duas ao mesmo tempo):
 *     pega o texto do capítulo, divide em trechos curtos e transforma cada um em áudio.
 *  2. Reprodução: recebe os pedaços de áudio e toca, um atrás do outro.
 * Entre as duas há uma fila curta (3 trechos). Como o Piper gera ~5x mais rápido
 * que a fala, a fila fica sempre cheia e o áudio não para.
 *
 * A cada trecho, a posição (capítulo + trecho) é salva no livro: ao voltar,
 * a leitura recomeça no trecho onde parou. Tocar com a tela apagada é o A5.
 */

enum class NarratorPhase { IDLE, PREPARING, PLAYING, PAUSED, ERROR }

data class NarratorState(
    val bookId: String? = null,
    val chapterIndex: Int = 0,
    val phase: NarratorPhase = NarratorPhase.IDLE,
    /** frase que está tocando (a partir de 1) e total de frases do capítulo */
    val sentence: Int = 0,
    val sentences: Int = 0,
    val message: String? = null,
    /** duração real do trecho atual (s), quando ele começou a tocar (SystemClock.elapsedRealtime) e quanto já tinha tocado ao pausar */
    val sentenceSec: Double = 0.0,
    val sentenceAt: Long = 0L,
    val heardSec: Double = 0.0,
) {
    /** quanto do trecho atual já foi ouvido, de 0 a 1 (para a barra andar suave entre trechos) */
    fun sentenceProgress(nowMs: Long): Float {
        if (sentenceSec <= 0.0) return 0f
        val heard = when (phase) {
            NarratorPhase.PLAYING -> if (sentenceAt > 0) (nowMs - sentenceAt) / 1000.0 else 0.0
            NarratorPhase.PAUSED -> heardSec
            else -> 0.0
        }
        return (heard / sentenceSec).coerceIn(0.0, 1.0).toFloat()
    }
}

class Narrator(
    private val context: Context,
    private val textStore: TextStore,
    private val books: BookRepository,
    private val installer: VoiceInstaller,
    /** A7 · dicionário de pronúncia, lido a cada trecho (vale na hora) */
    private val pronouncer: () -> Pronouncer = { Pronouncer.NONE },
    /** A7 · segundos de áudio que tocaram (estatísticas) */
    private val onListened: (Double) -> Unit = {},
    /** A7 · a leitura parou ou pausou (grava o tempo ouvido pendente) */
    private val onIdle: () -> Unit = {},
) {
    /** A7 · prévia de pronúncia: parada, preparando a voz (1ª vez) ou falando */
    enum class Preview { IDLE, PREPARING, SPEAKING }
    private val _previewing = MutableStateFlow(Preview.IDLE)
    val previewing: StateFlow<Preview> = _previewing
    @Volatile private var previewTrack: AudioTrack? = null
    private var previewJob: Job? = null

    /**
     * A7 · H1.2 — fala um texto curto com a voz do app (prévia do dicionário).
     * Pausa o livro antes; uma falha aqui vira aviso, sem mexer na leitura do livro.
     */
    fun preview(text: String, speed: Float = 1f, onError: (String) -> Unit = {}) {
        val t = text.trim()
        if (t.isEmpty() || _previewing.value != Preview.IDLE) return
        pause()
        _previewing.value = if (installer.isReady()) Preview.SPEAKING else Preview.PREPARING
        // fora do escopo da leitura: um erro da prévia não vira "erro do livro"
        previewJob = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            var focus: AudioFocusRequest? = null
            try {
                val audio = withContext(ttsThread) {
                    if (!installer.isReady()) installer.ensure()
                    _previewing.value = Preview.SPEAKING
                    engine().generate(text = t, sid = 0, speed = speed)
                }
                val samples = audio.samples
                if (samples.isEmpty()) return@launch
                focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).build()
                audioManager.requestAudioFocus(focus)
                val tr = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(
                        AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setSampleRate(audio.sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 4)
                    .build()
                previewTrack = tr
                try {
                    tr.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                    tr.play()
                    delay((samples.size * 1000L / audio.sampleRate) + 150)
                } finally {
                    previewTrack = null
                    runCatching { tr.stop() }
                    tr.release()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "falha na prévia", e)
                onError(if (e is NotEnoughSpaceException) e.message.orEmpty() else "Não consegui falar agora. Tente de novo.")
            } finally {
                focus?.let { audioManager.abandonAudioFocusRequest(it) }
                _previewing.value = Preview.IDLE
            }
        }
    }

    /** a leitura do livro começou: a prévia para (os dois áudios não se sobrepõem) */
    private fun stopPreview() {
        previewTrack?.let { runCatching { it.pause(); it.stop() } }
        previewJob?.cancel()
    }

    /**
     * A7 · H1.3 — o dicionário mudou com o livro tocando: recomeça do trecho atual,
     * para a palavra nova valer já (os trechos adiantados foram gerados com o dicionário antigo).
     */
    fun dictionaryChanged() {
        val st = _state.value
        val r = reading ?: return
        if (st.phase != NarratorPhase.PLAYING || st.bookId != r.book.id) return
        val current = heard()?.takeIf { it.bookId == r.book.id && it.chapter == r.chapter }?.sentence ?: (st.sentence - 1).coerceAtLeast(0)
        start(r.book, r.chapter, current)
    }

    /** qualquer falha da voz vira mensagem na tela, nunca derruba o app */
    private val onError = CoroutineExceptionHandler { _, e ->
        Log.e(TAG, "falha na narração", e)
        _state.update { it.copy(phase = NarratorPhase.ERROR, message = "A leitura parou por um erro: ${e.message ?: e.javaClass.simpleName}") }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + onError)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val ttsThread = Dispatchers.IO.limitedParallelism(1)

    private val _state = MutableStateFlow(NarratorState())
    val state: StateFlow<NarratorState> = _state

    private var tts: OfflineTts? = null
    @Volatile private var track: AudioTrack? = null
    private var job: Job? = null
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var focusRequest: AudioFocusRequest? = null

    fun hasText(book: Book): Boolean = textStore.hasChapter(book.id, 0)

    /** capítulo sendo lido agora: trechos e a duração real dos que já foram gerados (A5: pulos e barra) */
    private class Reading(val book: Book, val chapter: Int, val parts: List<String>, val durations: DoubleArray) {
        /** beta6 · caracteres acumulados até o início de cada trecho (o relógio da barra anda pelo tamanho, não pela contagem) */
        val cum: IntArray = ChapterClock.cumulative(parts.map { it.length })
        /** onde cada trecho começa no alto-falante (em amostras desde o início da leitura) e quantas amostras tem */
        val startFrame = LongArray(parts.size) { -1L }
        val frames = IntArray(parts.size)
        /** BUG-03: o áudio dos últimos trechos enviados ao alto-falante (para continuar na hora, sem gerar de novo) */
        val recent = LinkedHashMap<Int, FloatArray>()
        var rate = 22050
        /** continuando do meio de um trecho: o alto-falante novo começa "adiantado" por estas amostras */
        @Volatile var headShift = 0L
        /** até onde já foi escrito (o carimbo de tempo não passa daqui) */
        @Volatile var writtenEnd = 0L
    }

    /**
     * BUG-03 · ponto exato onde a pausa parou: trecho e amostra dentro dele (já com o recuo de ~2 s),
     * mais o áudio já gerado daquele trecho. O "Continuar" recomeça daqui num alto-falante novo.
     */
    private class ResumePoint(val book: Book, val chapter: Int, val sentence: Int, val offset: Int, val cached: Map<Int, FloatArray>)
    @Volatile private var resumePoint: ResumePoint? = null

    /** O que o alto-falante já tocou de verdade: trecho (a partir de 0) e quanto dele (0 a 1). */
    /** [fraction]: quanto do capítulo já foi ouvido (0 a 1), pesando cada trecho pelo tamanho (beta6) */
    data class Heard(val bookId: String, val chapter: Int, val sentence: Int, val within: Float, val fraction: Float = Float.NaN)

    /**
     * Posição real do áudio, lida do próprio alto-falante (não de estimativa):
     * a barra acompanha o som exatamente, e para junto na pausa.
     */
    fun heard(): Heard? {
        val r = reading ?: return null
        val t = track ?: return null
        val head = (playedFrames(t) ?: return null).coerceAtMost(r.writtenEnd) + r.headShift
        val idx = heardIndex(r.startFrame, head)
        if (idx < 0) return null // ainda tocando o fim do capítulo anterior
        val within = if (r.frames[idx] > 0) ((head - r.startFrame[idx]).toFloat() / r.frames[idx]).coerceIn(0f, 1f) else 0f
        return Heard(r.book.id, r.chapter, idx, within, ChapterClock.fraction(r.cum, idx, within))
    }

    /** beta6 · pesos do último capítulo lido: continuam valendo na pausa, quando o alto-falante já foi fechado */
    @Volatile private var weights: Triple<String, Int, IntArray>? = null

    /** fração do capítulo no trecho [sentence] (a partir de 0), pelo tamanho de cada trecho; null se o capítulo não está carregado */
    fun chapterFraction(bookId: String, chapter: Int, sentence: Int, within: Float): Float? {
        val w = weights?.takeIf { it.first == bookId && it.second == chapter } ?: return null
        return ChapterClock.fraction(w.third, sentence, within)
    }

    /** quanto do capítulo o trecho [sentence] representa (0 a 1); null se o capítulo não está carregado */
    fun sentenceShare(bookId: String, chapter: Int, sentence: Int): Double? {
        val w = weights?.takeIf { it.first == bookId && it.second == chapter } ?: return null
        return ChapterClock.share(w.third, sentence)
    }
    @Volatile private var reading: Reading? = null

    /**
     * Quantas amostras já saíram pelo alto-falante. Tocando, usa o carimbo de tempo do Android
     * (considera o atraso do próprio alto-falante); sem ele, a contagem simples.
     */
    private fun playedFrames(t: AudioTrack): Long? = runCatching {
        if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
            val ts = android.media.AudioTimestamp()
            if (t.getTimestamp(ts)) {
                val elapsed = System.nanoTime() - ts.nanoTime
                return@runCatching ts.framePosition + (elapsed * t.sampleRate / 1_000_000_000L).coerceAtLeast(0)
            }
        }
        t.playbackHeadPosition.toLong() and 0xFFFFFFFFL
    }.getOrNull()

    /** A5 · timer "fim do capítulo": ao terminar o capítulo atual, para e guarda o começo do próximo */
    @Volatile var pauseAtChapterEnd: Boolean = false
    /** avisado quando o timer "fim do capítulo" parou a leitura */
    var onChapterEndPause: (() -> Unit)? = null

    /**
     * A5 · voltar/avançar (beta6: 10 s por padrão, escolhido no Perfil): pula trechos inteiros até somar o tempo pedido (decisão D1).
     * Tocando, continua tocando do trecho novo; parado, só muda a posição salva.
     */
    fun seekBy(book: Book, deltaSec: Int) = seekWith(book) { parts, durations, chapter, current ->
        val t = SeekPlan.target(current, deltaSec, parts.map { it.length }, durations, SeekPlan.charsPerSec(parts, durations, book.speed))
        chapter to t
    }

    /** A6 · tocar num trecho do texto leva a leitura até ele. */
    fun seekToSentence(book: Book, chapter: Int, sentence: Int) = seekWith(book, chapter) { parts, _, ch, _ ->
        ch to sentence.coerceIn(0, (parts.size - 1).coerceAtLeast(0))
    }

    /** MEL-02 · trechos do capítulo, exatamente como a voz lê, com o parágrafo de cada um. Ler fora da thread principal. */
    fun chapterSegments(bookId: String, chapter: Int): List<Segment> {
        val text = textStore.chapterText(bookId, chapter) ?: return emptyList()
        return Sentences.segments(text)
    }

    /** A5 · barra de posição: vai ao trecho mais próximo da fração do capítulo (decisão D2). */
    fun seekToFraction(book: Book, chapter: Int, fraction: Float) = seekWith(book, chapter) { parts, _, ch, _ ->
        // beta6: a mesma régua do relógio (tamanho dos trechos), para a barra levar onde mostra
        ch to ChapterClock.sentenceAt(ChapterClock.cumulative(parts.map { it.length }), fraction)
    }

    private fun seekWith(
        book: Book,
        chapterOverride: Int? = null,
        plan: (parts: List<String>, durations: DoubleArray, chapter: Int, current: Int) -> Pair<Int, Int>,
    ) {
        val st = _state.value
        val active = st.bookId == book.id && (st.phase == NarratorPhase.PLAYING || st.phase == NarratorPhase.PREPARING)
        val reading = st.bookId == book.id && (st.phase == NarratorPhase.PLAYING || st.phase == NarratorPhase.PAUSED || st.phase == NarratorPhase.PREPARING)
        // o capítulo de agora: o que está sendo lido, ou o salvo no livro
        val expected = chapterOverride ?: if (reading) st.chapterIndex else book.position.chapterIndex
        val r = this.reading?.takeIf { it.book.id == book.id && it.chapter == expected }
        if (r != null) {
            val current = if (st.bookId == book.id && st.sentence > 0) st.sentence - 1 else book.position.sentence
            val (ch, t) = plan(r.parts, r.durations, r.chapter, current)
            jump(book, ch, t, r.parts.size, active)
            return
        }
        // capítulo ainda não lido nesta sessão: lê o texto para saber quantos trechos tem
        scope.launch {
            val ch = expected
            val text = withContext(Dispatchers.IO) { textStore.chapterText(book.id, ch) } ?: return@launch
            val parts = Sentences.split(text)
            if (parts.isEmpty()) return@launch
            // pausado (BUG-03): o trecho de agora é o da pausa, não o salvo pela esteira
            val rp = resumePoint?.takeIf { it.book.id == book.id && it.chapter == ch }
            val current = rp?.sentence ?: if (ch == book.position.chapterIndex) book.position.sentence else 0
            val (c, t) = plan(parts, DoubleArray(parts.size) { -1.0 }, ch, current)
            jump(book, c, t, parts.size, active)
        }
    }

    /** t == total: passou do fim do capítulo → começo do próximo */
    private fun jump(book: Book, chapter: Int, target: Int, total: Int, playing: Boolean) {
        var ch = chapter
        var t = target
        if (t >= total) {
            if (ch + 1 >= book.chapters.size) return
            ch += 1; t = 0
        }
        if (playing) {
            start(book, ch, t)
        } else {
            if (_state.value.phase == NarratorPhase.PAUSED && _state.value.bookId == book.id) stop()
            scope.launch {
                val chSec = book.chapters[ch].durationSec
                // total de trechos de outro capítulo não é conhecido aqui: a posição em segundos é estimada no próximo "Ouvir"
                savePosition(book, ch, t, if (ch == chapter) total else 0, chSec)
            }
        }
    }

    /** Continua o livro de onde parou (capítulo e trecho salvos). */
    fun play(book: Book) {
        // MEL-03: livro nunca ouvido começa no primeiro capítulo do sumário (não na capa ou nos créditos)
        val p = book.position
        if (book.lastPlayedAt == null && p.chapterIndex == 0 && p.sec == 0 && p.sentence == 0 && book.chapters.firstOrNull()?.front == true) {
            start(book, com.hubwise.books.domain.firstMainChapter(book.chapters), 0)
            return
        }
        start(book, p.chapterIndex, p.sentence)
    }

    /** Começa um capítulo do início (botões ◀ ▶). */
    fun playChapter(book: Book, chapterIndex: Int) = start(book, chapterIndex, 0)

    private fun start(book: Book, chapterIndex: Int, sentence: Int, offset: Int = 0, cached: Map<Int, FloatArray> = emptyMap()) {
        if (book.id in blocked) {
            _state.update { it.copy(message = "Organizando os capítulos deste livro. Tente de novo em instantes.") }
            return
        }
        stopPreview()
        resumePoint = null
        resumeOnFocus = false
        val previous = job
        previous?.cancel() // antes de destravar: o trecho seguinte não chega a ser salvo nem tocado
        unblockTrack()
        // já "preparando" agora: a notificação e o primeiro plano não piscam esperando a corrotina.
        // O trecho de destino já vai no estado (base 1), para o destaque não saltar para o começo.
        reading = null
        _state.value = NarratorState(book.id, chapterIndex.coerceAtLeast(0), NarratorPhase.PREPARING, sentence = sentence.coerceAtLeast(0) + 1, message = "Preparando a voz…")
        job = scope.launch {
            previous?.cancelAndJoin()
            runBook(book, chapterIndex.coerceIn(0, (book.chapters.size - 1).coerceAtLeast(0)), sentence.coerceAtLeast(0), offset, cached)
        }
    }

    /**
     * Pausa; durante o preparo, guarda a intenção (o áudio já nasce pausado).
     * [byFocus]: pausa pedida pelo sistema (notificação, outro app); a do usuário nunca volta sozinha.
     */
    fun pause(byFocus: Boolean = false) {
        if (!byFocus) resumeOnFocus = false
        val phase = _state.value.phase
        if (phase != NarratorPhase.PLAYING && phase != NarratorPhase.PREPARING) return
        // BUG-03: tocando de verdade, a pausa guarda o ponto exato e desliga o alto-falante.
        // (Pausar e retomar o mesmo alto-falante fazia a contagem pular para a frente em alguns
        // celulares, e o texto ficava adiantado até o fim do capítulo.)
        byFocusPause = byFocus
        if (phase == NarratorPhase.PLAYING && hardPause()) return
        runCatching { track?.pause() }
        // BUG-01: a esteira grava a posição um pouco antes do alto-falante (o trecho seguinte já
        // vai para o buffer); na pausa vale o trecho que estava sendo ouvido de verdade
        val h = heard()
        val r = reading
        if (h != null && r != null && r.book.id == h.bookId && r.chapter == h.chapter) {
            scope.launch { savePosition(r.book, h.chapter, h.sentence, r.parts.size, r.book.chapters.getOrNull(h.chapter)?.durationSec ?: 0) }
        }
        val now = SystemClock.elapsedRealtime()
        _state.update {
            val heard = if (it.sentenceAt > 0) ((now - it.sentenceAt) / 1000.0).coerceIn(0.0, it.sentenceSec) else 0.0
            it.copy(phase = NarratorPhase.PAUSED, heardSec = heard)
        }
        onIdle()
    }

    @Volatile private var byFocusPause = false

    private fun hardPause(): Boolean {
        val r = reading ?: return false
        val t = track ?: return false
        val h = heard() ?: return false
        if (h.bookId != r.book.id || h.chapter != r.chapter) return false
        val idx = h.sentence
        val cached = HashMap<Int, FloatArray>()
        val samples = synchronized(r.recent) {
            r.recent.forEach { (k, v) -> if (k >= idx) cached[k] = v }
            r.recent[idx]
        } ?: return false
        // recuo ao continuar (como nos apps de audiobook), sem voltar para o trecho anterior;
        // interrupção do sistema (notificação) recua menos: ela é curta e acontece toda hora
        val rewind = if (byFocusPause) REWIND_FOCUS_SEC else REWIND_SEC
        val offset = ((h.within * samples.size).toInt() - (rewind * r.rate).toInt()).coerceIn(0, (samples.size - 1).coerceAtLeast(0))
        resumePoint = ResumePoint(r.book, r.chapter, idx, offset, cached)
        runCatching { t.pause() }
        val previous = job
        previous?.cancel()
        unblockTrack()
        reading = null
        val secIn = offset.toDouble() / r.rate
        _state.update {
            it.copy(phase = NarratorPhase.PAUSED, sentence = idx + 1, heardSec = secIn, sentenceSec = samples.size.toDouble() / r.rate, message = null)
        }
        // a posição salva é a que vai ser retomada (reabrir o app continua do mesmo trecho)
        // não cancelável: um "continuar" logo em seguida espera a leitura antiga acabar e a posição ser salva
        job = scope.launch {
            withContext(kotlinx.coroutines.NonCancellable) {
                previous?.join()
                savePosition(r.book, r.chapter, idx, r.parts.size, r.book.chapters.getOrNull(r.chapter)?.durationSec ?: 0)
            }
        }
        onIdle()
        return true
    }

    fun resume() {
        if (_state.value.phase != NarratorPhase.PAUSED) return
        resumeOnFocus = false
        val rp = resumePoint
        if (rp != null && rp.book.id == _state.value.bookId) {
            // BUG-03: alto-falante novo, a partir do ponto guardado (o áudio do trecho já está pronto)
            if (!requestFocus()) {
                _state.update { it.copy(message = "Outro app está usando o áudio. Tente de novo.") }
                return
            }
            start(rp.book, rp.chapter, rp.sentence, rp.offset, rp.cached)
            return
        }
        if (!requestFocus()) {
            _state.update { it.copy(message = "Outro app está usando o áudio. Tente de novo.") }
            return
        }
        runCatching { track?.play() }
        val now = SystemClock.elapsedRealtime()
        // o relógio do trecho continua de onde parou
        _state.update { it.copy(phase = NarratorPhase.PLAYING, message = null, sentenceAt = now - (it.heardSec * 1000).toLong()) }
    }

    /**
     * MEL-03: os capítulos deste livro vão ser trocados (reimportação). Se ele está no narrador,
     * para e espera terminar — inclusive o último salvamento da posição, para não gravar depois.
     */
    suspend fun release(bookId: String) {
        blocked += bookId
        val cleanup = withContext(Dispatchers.Main) {
            if (_state.value.bookId != bookId && reading?.book?.id != bookId && resumePoint?.book?.id != bookId) null
            else { stop(); job }
        }
        cleanup?.join()
    }

    /** MEL-03: capítulos trocados; o livro pode tocar de novo (com a divisão nova) */
    fun unblock(bookId: String) {
        blocked -= bookId
    }

    /** livros com os capítulos sendo trocados agora: não tocam nem gravam posição */
    private val blocked: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    fun stop() {
        resumePoint = null
        resumeOnFocus = false
        val previous = job
        previous?.cancel()
        unblockTrack()
        reading = null
        // a limpeza também vira o "job atual": um play logo depois espera ela terminar
        job = scope.launch {
            previous?.cancelAndJoin()
            abandonFocus()
            _state.value = NarratorState()
            onIdle()
        }
    }

    private suspend fun runBook(book: Book, startChapter: Int, startSentence: Int, startOffset: Int = 0, cached: Map<Int, FloatArray> = emptyMap()) {
        var out: AudioTrack? = null
        try {
            out = readBook(book, startChapter, startSentence, startOffset, cached) { out = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "falha na narração", e)
            abandonFocus()
            onIdle()
            _state.update { it.copy(phase = NarratorPhase.ERROR, message = e.message ?: "Não foi possível ler o livro.") }
        } finally {
            // cada leitura libera só o alto-falante que ela mesma criou
            out?.let { releaseTrack(it) }
        }
    }

    private suspend fun readBook(
        book: Book,
        startChapter: Int,
        startSentence: Int,
        startOffset: Int,
        cached: Map<Int, FloatArray>,
        created: (AudioTrack) -> Unit,
    ): AudioTrack? {
        var offset = startOffset
        var reuse = cached
        var chapter = startChapter
        var skip = startSentence
        // livro ouvido antes do A4b (ou migrado): só tem os segundos, não o trecho
        var estimateFromSec = startSentence == 0 && startChapter == book.position.chapterIndex && book.position.sentence == 0 && book.position.sec > 0
        var framesWritten = 0L
        var played = 0
        // A8: livro restaurado do backup sem o texto: não toca nem marca como terminado
        if (!textStore.hasChapter(book.id, 0)) {
            _state.value = NarratorState(book.id, startChapter, NarratorPhase.ERROR, message = "O texto deste livro não está neste celular. Importe o mesmo arquivo de novo.")
            return null
        }
        _state.update {
            // pausado durante o preparo (fone tirado, timer, ligação): continua pausado
            val paused = it.bookId == book.id && it.phase == NarratorPhase.PAUSED
            NarratorState(book.id, chapter, if (paused) NarratorPhase.PAUSED else NarratorPhase.PREPARING, sentence = it.sentence, message = if (paused) null else "Preparando a voz…")
        }
        val engine = withContext(ttsThread) {
            if (!installer.isReady()) {
                installer.ensure { p ->
                    _state.update { if (it.phase == NarratorPhase.PREPARING) it.copy(message = "Preparando a voz (só na primeira vez)… ${(p * 100).toInt()}%") else it }
                }
            }
            engine()
        }
        if (!requestFocus()) {
            _state.value = NarratorState(book.id, chapter, NarratorPhase.ERROR, message = "Outro app está usando o áudio. Tente de novo.")
            return null
        }
        val out = newTrack(engine.sampleRate())
        created(out)
        track = out
        // pausado no preparo: o alto-falante só começa no "Continuar"
        if (_state.value.phase != NarratorPhase.PAUSED) out.play()

        while (coroutineContext.isActive && chapter < book.chapters.size) {
            val text = withContext(Dispatchers.IO) { textStore.chapterText(book.id, chapter) }
            if (text.isNullOrBlank()) { chapter++; skip = 0; continue }
            val parts = Sentences.split(text)
            val ch = chapter
            val chapterSec = book.chapters[ch].durationSec
            if (estimateFromSec && ch == book.position.chapterIndex && chapterSec > 0) {
                skip = (book.position.sec.toLong() * parts.size / chapterSec).toInt()
            }
            estimateFromSec = false
            val first = skip.coerceAtMost((parts.size - 1).coerceAtLeast(0))
            skip = 0
            _state.update { old ->
                // base 1, como no resto: "trecho first+1 de N" (o próximo a tocar)
                NarratorState(book.id, ch, if (old.phase == NarratorPhase.PAUSED) NarratorPhase.PAUSED else NarratorPhase.PLAYING, first + 1, parts.size)
            }
            val durations = DoubleArray(parts.size) { -1.0 }
            reading = Reading(book, ch, parts, durations).also {
                it.rate = engine.sampleRate()
                weights = Triple(book.id, ch, it.cum)
            }
            val rate = engine.sampleRate().toDouble()
            // áudio já gerado vale só para o capítulo em que foi guardado
            val ready = if (ch == startChapter) reuse else emptyMap()
            reuse = emptyMap()

            val queue = Channel<FloatArray>(capacity = 3)
            coroutineScope {
                val producer = launch(ttsThread) {
                    for (k in first until parts.size) {
                        if (!isActive) break
                        // A7: as palavras do dicionário saem como devem soar (o texto da tela não muda)
                        // BUG-03: trecho já gerado antes da pausa sai na hora
                        val samples = ready[k] ?: engine.generate(text = pronouncer().apply(parts[k]), sid = 0, speed = book.speed).samples
                        queue.send(samples)
                    }
                    queue.close()
                }
                var idx = first
                try {
                    for (samples in queue) {
                        ensureActive()
                        // pausado: a esteira espera aqui. Nada de empurrar trechos para o buffer,
                        // avançar a barra ou salvar uma posição que ninguém ouviu.
                        if (_state.value.phase == NarratorPhase.PAUSED) {
                            _state.first { it.phase != NarratorPhase.PAUSED || it.bookId != book.id }
                            ensureActive()
                        }
                        // salva ANTES de tocar: ao voltar, o trecho interrompido é repetido do começo
                        val saved = savePosition(book, ch, idx, parts.size, chapterSec)
                        if (!saved) {
                            // o livro foi removido enquanto tocava: para sem erro
                            _state.value = NarratorState()
                            producer.cancel()
                            return@coroutineScope
                        }
                        val n = idx + 1
                        durations[idx] = samples.size / rate
                        // continuando de uma pausa: o primeiro trecho começa do ponto guardado
                        val from = if (offset in 1 until samples.size) offset else 0
                        offset = 0
                        reading?.let { r ->
                            if (r.chapter == ch) {
                                if (from > 0) r.headShift = from.toLong()
                                r.startFrame[idx] = framesWritten + r.headShift - from
                                r.frames[idx] = samples.size
                                synchronized(r.recent) {
                                    r.recent[idx] = samples
                                    // guarda só os últimos trechos (memória)
                                    while (r.recent.size > 4) r.recent.remove(r.recent.keys.first())
                                }
                            }
                        }
                        // relógio do trecho: continuando do meio, ele já "começou" alguns segundos antes
                        val at = SystemClock.elapsedRealtime() - (from / rate * 1000).toLong()
                        _state.update { it.copy(sentence = n, sentenceSec = durations[idx], sentenceAt = at, heardSec = 0.0) }
                        // bloqueia enquanto o áudio toca (ou enquanto está pausado): é o "relógio" da leitura
                        val written = withContext(Dispatchers.IO) { out.write(samples, from, samples.size - from, AudioTrack.WRITE_BLOCKING) }
                        ensureActive() // parado/trocado durante o trecho: não segue para o próximo
                        if (written < 0) throw IllegalStateException("o alto-falante parou (código $written)")
                        framesWritten += samples.size - from
                        reading?.let { r -> if (r.chapter == ch) r.writtenEnd = framesWritten }
                        onListened((samples.size - from) / rate)
                        played++
                        idx++
                    }
                } finally {
                    producer.cancel()
                }
            }
            if (_state.value.bookId == null) { abandonFocus(); return out }
            if (pauseAtChapterEnd && ch + 1 < book.chapters.size) {
                // A5 · timer "fim do capítulo": deixa o fim tocar, guarda o começo do próximo e para
                pauseAtChapterEnd = false
                drain(out, framesWritten)
                savePosition(book, ch + 1, 0, 0, book.chapters[ch + 1].durationSec)
                abandonFocus()
                _state.value = NarratorState(book.id, ch + 1, NarratorPhase.IDLE, message = "Timer: pausado no fim do capítulo.")
                onIdle()
                onChapterEndPause?.invoke()
                return out
            }
            chapter++
            if (chapter < book.chapters.size && played > 0) {
                // A7 · D4: ~1 s de silêncio entre capítulos, como nos audiobooks (respeita a pausa)
                val silence = FloatArray(rate.toInt())
                if (_state.value.phase == NarratorPhase.PAUSED) _state.first { it.phase != NarratorPhase.PAUSED || it.bookId != book.id }
                coroutineContext.ensureActive()
                withContext(Dispatchers.IO) { out.write(silence, 0, silence.size, AudioTrack.WRITE_BLOCKING) }
                framesWritten += silence.size
            }
        }
        if (chapter >= book.chapters.size && played == 0) {
            abandonFocus()
            _state.value = NarratorState(book.id, startChapter, NarratorPhase.ERROR, message = "Este livro não tem texto para ler a partir deste capítulo.")
            return out
        }
        if (chapter >= book.chapters.size) {
            drain(out, framesWritten)
            if (pauseAtChapterEnd) {
                // o timer "fim do capítulo" no último capítulo termina junto com o livro
                pauseAtChapterEnd = false
                onChapterEndPause?.invoke()
            }
            val last = book.chapters.size - 1
            books.update(book.id) {
                it.copy(completed = true, position = Position(last, book.chapters[last].durationSec, 0))
            }
            abandonFocus()
            _state.value = NarratorState(book.id, last, NarratorPhase.IDLE, message = "Fim do livro.")
            onIdle()
        }
        return out
    }

    /** deixa o alto-falante tocar o que ainda está no buffer (até 3 s) antes de parar */
    private suspend fun drain(out: AudioTrack, framesWritten: Long) = withContext(Dispatchers.IO) {
        runCatching { out.stop() }
        val until = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < until && out.playbackHeadPosition.toLong() and 0xFFFFFFFFL < framesWritten) Thread.sleep(50)
    }

    /** grava capítulo + trecho (e os segundos estimados, para a barra de progresso); false = livro não existe mais */
    private suspend fun savePosition(book: Book, chapter: Int, sentence: Int, total: Int, chapterSec: Int): Boolean {
        // beta6: os segundos seguem a mesma régua da barra (tamanho dos trechos), para a barra não pular ao parar ou reabrir
        val cum = weights?.takeIf { it.first == book.id && it.second == chapter && it.third.size == total + 1 }?.third
        val sec = when {
            total <= 0 -> 0
            cum != null && cum.last() > 0 -> (chapterSec.toLong() * cum[sentence.coerceIn(0, total)] / cum.last()).toInt()
            else -> (chapterSec.toLong() * sentence / total).toInt()
        }
        val expect = book.chapters.getOrNull(chapter)
        return books.update(book.id) {
            // MEL-03: os capítulos foram trocados (reimportação) depois que este livro começou a tocar:
            // a posição antiga não vale para a divisão nova, então não grava por cima da posição convertida
            if (book.id in blocked || it.chapters.getOrNull(chapter) != expect) return@update it
            // MEL-01: tocou de verdade → "Lendo" (e sai da fila / do Quero ler)
            it.copy(
                position = Position(chapter, sec, sentence),
                lastPlayedAt = System.currentTimeMillis(),
                completed = false,
                shelf = com.hubwise.books.domain.Shelf.STARTED,
                queueOrder = 0,
            )
        } != null
    }

    private fun engine(): OfflineTts {
        tts?.let { return it }
        val dir = installer.dir
        val model = File(dir, MODEL_FILE)
        val tokens = File(dir, "tokens.txt")
        val espeak = File(dir, "espeak-ng-data")
        check(model.isFile && tokens.isFile && File(espeak, "phontab").isFile) { "A voz não foi preparada. Tente de novo." }
        val config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(
                    model = model.absolutePath,
                    tokens = tokens.absolutePath,
                    dataDir = espeak.absolutePath,
                ),
                numThreads = THREADS,
                debug = false,
                provider = "cpu",
            ),
        )
        return OfflineTts(assetManager = null, config = config).also { tts = it }
    }

    private fun newTrack(sampleRate: Int): AudioTrack {
        val min = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        return AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(min * 4)
            .build()
    }

    /** Para o alto-falante: destrava a esteira de reprodução, que fica esperando o áudio tocar. */
    private fun unblockTrack() {
        track?.let { runCatching { it.pause(); it.flush(); it.stop() } }
    }

    private fun releaseTrack(t: AudioTrack) {
        if (track === t) track = null
        runCatching { t.pause(); t.flush(); t.stop() }
        t.release()
    }

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /**
     * BUG-03 · como no Spotify: notificação, mensagem ou áudio curto pausam e a leitura volta
     * sozinha quando o som acaba; ligação, outro app tocando ou pausa do usuário ficam pausados.
     */
    @Volatile private var resumeOnFocus = false
    @Volatile private var callWatch: Job? = null
    @Volatile private var focusLostAt = 0L

    private fun inCall(): Boolean = when (audioManager.mode) {
        AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION, AudioManager.MODE_RINGTONE -> true
        else -> false
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            // voz falada não fica boa "abaixada" por baixo de outro som: pausa em todos os casos
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val wasPlaying = _state.value.phase == NarratorPhase.PLAYING || _state.value.phase == NarratorPhase.PREPARING
                pause(byFocus = true)
                resumeOnFocus = wasPlaying && FocusRules.mayResume(inCall())
                focusLostAt = SystemClock.elapsedRealtime()
                // se virar ligação enquanto espera (ex.: chamada de app que toca em modo normal), não volta mais
                callWatch?.cancel()
                if (resumeOnFocus) {
                    callWatch = scope.launch {
                        while (resumeOnFocus && SystemClock.elapsedRealtime() - focusLostAt <= FocusRules.MAX_WAIT_MS) {
                            if (inCall()) resumeOnFocus = false
                            delay(500)
                        }
                    }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                // outro app assumiu o áudio de vez (música, vídeo): fica pausado
                pause()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val back = FocusRules.shouldResume(resumeOnFocus, inCall(), SystemClock.elapsedRealtime() - focusLostAt)
                resumeOnFocus = false
                callWatch?.cancel()
                if (back && _state.value.phase == NarratorPhase.PAUSED) resume()
            }
        }
    }

    private fun requestFocus(): Boolean {
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(focusListener, android.os.Handler(android.os.Looper.getMainLooper()))
            .build()
            .also { focusRequest = it }
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    companion object {
        /** BUG-03: ao continuar, repete os últimos ~2 s */
        const val REWIND_SEC = 2.0
        /** depois de notificação/mensagem: recuo menor */
        const val REWIND_FOCUS_SEC = 1.0

        /**
         * Trecho que o alto-falante está tocando: o último já começado (início <= cabeça).
         * Trechos antes do ponto de partida nunca tocaram nesta leitura (início = -1) e são
         * pulados; depois deles, -1 é trecho que ainda não chegou. (BUG-01: antes, um -1 no
         * começo encerrava a busca, e ao continuar do meio do capítulo nada era encontrado.)
         */
        internal fun heardIndex(startFrame: LongArray, head: Long): Int {
            var idx = -1
            for (i in startFrame.indices) {
                val s = startFrame[i]
                if (s < 0) {
                    if (idx >= 0) break else continue
                }
                if (s > head) break
                idx = i
            }
            return idx
        }

        private const val TAG = "Narrator"
        const val VOICE_DIR = "piper-faber"
        /** muda quando a voz embutida no APK mudar: força copiar de novo */
        const val VOICE_VERSION = "piper-pt_BR-faber-medium/1"
        const val VOICE_SIZE_MB = 80
        const val MODEL_FILE = "pt_BR-faber-medium.onnx"
        /** 2 threads: o melhor resultado no POCO X6 Pro (spike A0) */
        const val THREADS = 2
    }
}

/** BUG-03 · regras do "voltar sozinho" depois de uma interrupção do sistema */
object FocusRules {
    /** interrupção longa demais (ex.: gravação de voz): não volta de surpresa */
    const val MAX_WAIT_MS = 5 * 60 * 1000L

    fun mayResume(inCall: Boolean): Boolean = !inCall

    fun shouldResume(pending: Boolean, inCall: Boolean, waitedMs: Long): Boolean =
        pending && !inCall && waitedMs <= MAX_WAIT_MS
}

/** BUG-02 / MEL-02 · trecho lido pela voz, com o parágrafo do livro a que pertence */
data class Segment(val text: String, val paragraph: Int, val heading: Boolean)

/** Divide o texto em trechos curtos, para a voz começar a falar logo. */
object Sentences {
    private const val MAX = 280
    private const val MIN = 40
    private val TERMINAL = Regex("[.!?…:;\"”»’')\\]]$")
    /** começa como fala ou citação: nunca é título */
    private val SPEECH = Regex("^[—–\"“«‘']")

    fun split(text: String): List<String> = segments(text).map { it.text }

    /**
     * Divide o capítulo em trechos sem nunca juntar dois parágrafos do livro
     * (BUG-02: o título "22" grudava na primeira frase). Os parágrafos vêm das
     * linhas em branco do texto importado. Título no começo do capítulo (curto,
     * sem pontuação final) vira um trecho próprio, marcado como título.
     */
    fun segments(text: String): List<Segment> {
        val paragraphs = paragraphs(text)
        val out = ArrayList<Segment>()
        var titles = true // título só no começo: enquanto tudo antes também foi título
        paragraphs.forEachIndexed { pi, para ->
            val heading = titles && pi < 3 && pi < paragraphs.lastIndex && para.length <= 80 &&
                !TERMINAL.containsMatchIn(para) && !SPEECH.containsMatchIn(para)
            if (!heading) titles = false
            if (heading) {
                out += Segment(para, pi, true)
                return@forEachIndexed
            }
            val raw = para.split(Regex("(?<=[.!?…;:])\\s+")).flatMap { breakLong(it) }
            val acc = StringBuilder()
            for (sn in raw) {
                if (acc.isNotEmpty() && acc.length + sn.length + 1 > MAX) {
                    out += Segment(acc.toString(), pi, false); acc.clear()
                }
                if (acc.isNotEmpty()) acc.append(' ')
                acc.append(sn)
                if (acc.length >= MIN) { out += Segment(acc.toString(), pi, false); acc.clear() }
            }
            if (acc.isNotBlank()) out += Segment(acc.toString(), pi, false)
        }
        return out.filter { it.text.any(Char::isLetterOrDigit) }
    }

    /**
     * Parágrafos do texto (separados por linha em branco), cada um numa linha só.
     * Parágrafo que termina sem pontuação e é seguido por um que começa com
     * minúscula é a mesma frase quebrada (virada de página de PDF): junta.
     */
    fun paragraphs(text: String): List<String> {
        val out = ArrayList<String>()
        for (p in text.split(Regex("\\n\\s*\\n")).flatMap { lineParagraphs(it) }) {
            if (p.isEmpty()) continue
            val prev = out.lastOrNull()
            if (prev != null && !TERMINAL.containsMatchIn(prev) && p.first().isLowerCase()) {
                out[out.lastIndex] = "$prev $p"
            } else {
                out += p
            }
        }
        return out
    }

    /**
     * Dentro de um bloco sem linha em branco (TXT com um parágrafo por linha, ou
     * texto quebrado em linhas): linha que termina com pontuação, ou linha curta
     * sem pontuação no começo do bloco (título "22"), fecha o parágrafo.
     * Linhas quebradas no meio da frase são juntadas.
     */
    private fun lineParagraphs(block: String): List<String> {
        // linhas sem letras (separadores como "* * *") não viram fala
        val lines = block.lines().map { it.trim() }.filter { l -> l.any(Char::isLetterOrDigit) }
        val out = ArrayList<String>()
        val acc = StringBuilder()
        lines.forEachIndexed { i, l ->
            if (acc.isNotEmpty()) acc.append(' ')
            acc.append(l)
            val last = i == lines.lastIndex
            val ends = TERMINAL.containsMatchIn(l)
            val shortTitle = out.isEmpty() && acc.length == l.length && l.length <= 40 && !ends && !last &&
                lines[i + 1].firstOrNull()?.isUpperCase() == true
            if (last || ends || shortTitle) {
                out += acc.toString().replace(Regex("\\s+"), " ").trim()
                acc.clear()
            }
        }
        return out
    }

    /** posição salva com a divisão antiga (antes do BUG-02): letras e números até o trecho [k] */
    fun lettersBefore(parts: List<String>, k: Int): Int = parts.take(k.coerceIn(0, parts.size)).sumOf { p -> p.count(Char::isLetterOrDigit) }

    /** o trecho novo que começa mais perto (sem passar) da mesma posição do texto */
    fun remap(oldParts: List<String>, newParts: List<String>, oldIndex: Int): Int {
        val target = lettersBefore(oldParts, oldIndex)
        var acc = 0
        var j = 0
        while (j < newParts.size) {
            val n = newParts[j].count(Char::isLetterOrDigit)
            if (acc + n > target) break
            acc += n
            j++
        }
        return j.coerceAtMost((newParts.size - 1).coerceAtLeast(0))
    }

    /** a divisão antiga (até a v0.9.3), só para converter posições salvas */
    fun legacySplit(text: String): List<String> {
        val clean = text.lines().filter { l -> l.any(Char::isLetterOrDigit) }.joinToString(" ")
        val raw = clean.replace(Regex("\\s+"), " ").trim()
            .split(Regex("(?<=[.!?…;:])\\s+"))
            .flatMap { breakLong(it) }
        val out = ArrayList<String>()
        val acc = StringBuilder()
        for (s in raw) {
            if (acc.isNotEmpty() && acc.length + s.length + 1 > MAX) {
                out += acc.toString(); acc.clear()
            }
            if (acc.isNotEmpty()) acc.append(' ')
            acc.append(s)
            if (acc.length >= MIN) { out += acc.toString(); acc.clear() }
        }
        if (acc.isNotBlank()) out += acc.toString()
        return out.filter { it.any(Char::isLetterOrDigit) }
    }

    private fun breakLong(s: String): List<String> {
        if (s.length <= MAX) return listOf(s)
        val parts = ArrayList<String>()
        var rest = s
        while (rest.length > MAX) {
            val cut = rest.lastIndexOf(", ", MAX).takeIf { it > MIN }?.plus(1)
                ?: rest.lastIndexOf(' ', MAX).takeIf { it > MIN }
                ?: MAX
            parts += rest.substring(0, cut).trim()
            rest = rest.substring(cut).trim()
        }
        if (rest.isNotEmpty()) parts += rest
        return parts
    }
}

/** A5 · cálculo dos pulos de −15 s / +30 s em trechos inteiros (decisão D1). */
object SeekPlan {
    /** caracteres falados por segundo: medido nos trechos já gerados; senão, estimativa da voz Faber */
    fun charsPerSec(parts: List<String>, durations: DoubleArray, speed: Float): Double {
        var chars = 0L
        var sec = 0.0
        durations.forEachIndexed { i, d -> if (d > 0) { chars += parts[i].length; sec += d } }
        return if (sec >= 3.0) chars / sec else 14.0 * speed
    }

    /**
     * Trecho de destino a partir do trecho [current] (0-based). Devolve um índice entre 0 e
     * lengths.size; lengths.size significa "passou do fim do capítulo".
     */
    fun target(current: Int, deltaSec: Int, lengths: List<Int>, durations: DoubleArray, charsPerSec: Double): Int {
        if (lengths.isEmpty()) return 0
        val cur = current.coerceIn(0, lengths.size - 1)
        fun dur(i: Int) = durations.getOrNull(i)?.takeIf { it > 0 } ?: (lengths[i] / charsPerSec)
        if (deltaSec < 0) {
            // volta trechos anteriores até somar o tempo; o trecho atual recomeça do início
            var t = cur
            var acc = 0.0
            while (t > 0 && acc < -deltaSec) { t--; acc += dur(t) }
            return t
        }
        // avança: o trecho atual conta inteiro; pula até o início de um trecho pelo menos deltaSec à frente
        var t = cur
        var acc = dur(cur)
        while (acc < deltaSec) {
            t++
            if (t >= lengths.size) return lengths.size
            acc += dur(t)
        }
        return (t + 1).coerceAtMost(lengths.size)
    }
}

/**
 * beta6 · relógio do capítulo. Antes, cada trecho valia o mesmo pedaço da barra: numa frase longa
 * o tempo "parava" e na seguinte dava um pulo. Agora cada trecho vale pelo número de caracteres,
 * que acompanha o tempo de fala, e o relógio corre por igual.
 */
object ChapterClock {
    /** [lengths] = tamanho de cada trecho → somas acumuladas (tamanho n+1; o último é o total) */
    fun cumulative(lengths: List<Int>): IntArray {
        val out = IntArray(lengths.size + 1)
        lengths.forEachIndexed { i, n -> out[i + 1] = out[i] + n.coerceAtLeast(1) }
        return out
    }

    fun fraction(cum: IntArray, sentence: Int, within: Float): Float {
        val total = cum.lastOrNull() ?: 0
        if (total <= 0 || cum.size < 2) return 0f
        val i = sentence.coerceIn(0, cum.size - 2)
        val here = cum[i] + (cum[i + 1] - cum[i]) * within.coerceIn(0f, 1f)
        return (here / total).coerceIn(0f, 1f)
    }

    /** trecho (a partir de 0) em que cai a fração [f] do capítulo */
    fun sentenceAt(cum: IntArray, f: Float): Int {
        val total = cum.lastOrNull() ?: 0
        if (total <= 0 || cum.size < 2) return 0
        val target = f.coerceIn(0f, 1f) * total
        var i = 0
        while (i < cum.size - 2 && cum[i + 1] <= target) i++
        return i
    }

    fun share(cum: IntArray, sentence: Int): Double {
        val total = cum.lastOrNull() ?: 0
        if (total <= 0 || cum.size < 2) return 0.0
        val i = sentence.coerceIn(0, cum.size - 2)
        return (cum[i + 1] - cum[i]).toDouble() / total
    }
}
