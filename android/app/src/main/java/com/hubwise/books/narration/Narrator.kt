package com.hubwise.books.narration

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.hubwise.books.data.BookRepository
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.Position
import com.hubwise.books.importer.TextStore
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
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
 * PRÉVIA DO A4b — narração ao vivo com o Piper faber (decisão do spike A0).
 *
 * Como funciona, em duas "esteiras" que andam juntas:
 *  1. Geração (uma thread só, porque o motor não aceita duas ao mesmo tempo):
 *     pega o texto do capítulo, divide em frases e transforma cada frase em áudio.
 *  2. Reprodução: recebe os pedaços de áudio e toca, um atrás do outro.
 * Entre as duas há uma fila curta (3 frases). Como o Piper gera ~5x mais rápido
 * que a fala, a fila fica sempre cheia e o áudio não para.
 *
 * Fica para o A4b oficial: baixar a voz pelo app, guardar a posição dentro do
 * capítulo e testes com o motor. Fica para o A5: tocar com a tela apagada.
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
)

class Narrator(
    private val context: Context,
    private val textStore: TextStore,
    private val books: BookRepository,
) {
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

    /** pasta da voz no celular (copiada pelo adb push nesta prévia) */
    val voiceDir: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "vozes/$VOICE_DIR")

    fun hasText(book: Book): Boolean = textStore.hasChapter(book.id, 0)

    /** Toca o livro a partir do capítulo salvo (ou do capítulo pedido). */
    fun play(book: Book, chapterIndex: Int = book.position.chapterIndex) {
        val previous = job
        unblockTrack()
        job = scope.launch {
            previous?.cancelAndJoin()
            runBook(book, chapterIndex.coerceIn(0, (book.chapters.size - 1).coerceAtLeast(0)))
        }
    }

    fun pause() {
        if (_state.value.phase != NarratorPhase.PLAYING) return
        runCatching { track?.pause() }
        _state.update { it.copy(phase = NarratorPhase.PAUSED) }
    }

    fun resume() {
        if (_state.value.phase != NarratorPhase.PAUSED) return
        if (!requestFocus()) return
        runCatching { track?.play() }
        _state.update { it.copy(phase = NarratorPhase.PLAYING) }
    }

    fun stop() {
        val previous = job
        unblockTrack()
        // a limpeza também vira o "job atual": um play logo depois espera ela terminar
        job = scope.launch {
            previous?.cancelAndJoin()
            abandonFocus()
            _state.value = NarratorState()
        }
    }

    private suspend fun runBook(book: Book, startChapter: Int) {
        var out: AudioTrack? = null
        try {
            out = readBook(book, startChapter) { out = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "falha na narração", e)
            abandonFocus()
            _state.update { it.copy(phase = NarratorPhase.ERROR, message = e.message ?: "Não foi possível ler o livro.") }
        } finally {
            // cada leitura libera só o alto-falante que ela mesma criou
            out?.let { releaseTrack(it) }
        }
    }

    private suspend fun readBook(book: Book, startChapter: Int, created: (AudioTrack) -> Unit): AudioTrack? {
        var chapter = startChapter
        _state.value = NarratorState(book.id, chapter, NarratorPhase.PREPARING, message = "Preparando a voz…")
        val engine = withContext(ttsThread) { engine() }
        if (!requestFocus()) {
            _state.value = NarratorState(book.id, chapter, NarratorPhase.ERROR, message = "Outro app está usando o áudio. Tente de novo.")
            return null
        }
        val out = newTrack(engine.sampleRate())
        created(out)
        track = out
        out.play()

        while (coroutineContext.isActive && chapter < book.chapters.size) {
            val text = withContext(Dispatchers.IO) { textStore.chapterText(book.id, chapter) }
            if (text.isNullOrBlank()) { chapter++; continue }
            books.update(book.id) { it.copy(position = Position(chapter, 0), lastPlayedAt = System.currentTimeMillis()) }
            val parts = Sentences.split(text)
            val ch = chapter
            _state.update { old ->
                NarratorState(book.id, ch, if (old.phase == NarratorPhase.PAUSED) NarratorPhase.PAUSED else NarratorPhase.PLAYING, 0, parts.size)
            }

            val queue = Channel<FloatArray>(capacity = 3)
            coroutineScope {
                val producer = launch(ttsThread) {
                    for (p in parts) {
                        if (!isActive) break
                        val audio = engine.generate(text = p, sid = 0, speed = book.speed)
                        queue.send(audio.samples)
                    }
                    queue.close()
                }
                var i = 0
                try {
                    for (samples in queue) {
                        i++
                        val n = i
                        _state.update { it.copy(sentence = n) }
                        // bloqueia enquanto o áudio toca (ou enquanto está pausado): é o "relógio" da leitura
                        val written = withContext(Dispatchers.IO) { out.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING) }
                        if (written < 0) throw IllegalStateException("o alto-falante parou (código $written)")
                    }
                } finally {
                    producer.cancel()
                }
            }
            chapter++
        }
        if (chapter >= book.chapters.size) {
            // fim do livro: espera o último pedaço sair do alto-falante
            withContext(Dispatchers.IO) { Thread.sleep(600) }
            books.update(book.id) { it.copy(completed = true) }
            abandonFocus()
            _state.value = NarratorState(book.id, book.chapters.size - 1, NarratorPhase.IDLE, message = "Fim do livro.")
        }
        return out
    }

    private fun engine(): OfflineTts {
        tts?.let { return it }
        val dir = voiceDir
        val model = File(dir, MODEL_FILE)
        val tokens = File(dir, "tokens.txt")
        val espeak = File(dir, "espeak-ng-data")
        if (!model.isFile || !tokens.isFile || !File(espeak, "phontab").isFile) {
            throw IllegalStateException(
                "A voz Piper faber ainda não está no celular. Copie a pasta piper-faber para: ${dir.parentFile?.absolutePath}",
            )
        }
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

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
        }
    }

    private fun requestFocus(): Boolean {
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
            .also { focusRequest = it }
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    companion object {
        private const val TAG = "Narrator"
        const val VOICE_DIR = "piper-faber"
        const val MODEL_FILE = "pt_BR-faber-medium.onnx"
        /** 2 threads: o melhor resultado no POCO X6 Pro (spike A0) */
        const val THREADS = 2
    }
}

/** Divide o texto em trechos curtos, para a voz começar a falar logo. */
object Sentences {
    private const val MAX = 280
    private const val MIN = 40

    fun split(text: String): List<String> {
        // linhas sem letras (separadores como "* * *") não viram fala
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
