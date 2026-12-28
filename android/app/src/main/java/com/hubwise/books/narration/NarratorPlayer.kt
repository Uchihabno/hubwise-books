package com.hubwise.books.narration

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.hubwise.books.domain.Book
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch

/*
 * A5 · ponte entre o Narrator e a sessão de mídia padrão do Android (Media3).
 *
 * O Android não sabe tocar a nossa voz (ela é gerada na hora, trecho a trecho),
 * mas sabe mostrar notificação, tela de bloqueio, botões do fone, Bluetooth,
 * Android Auto e relógio para qualquer "Player". Este Player só traduz:
 *   tocar/pausar → Narrator · ⏮ ⏭ → capítulos · voltar/avançar (padrão 10 s) → pulos por trecho.
 * Cada capítulo é um item da lista; o livro é a lista.
 */
@OptIn(UnstableApi::class)
class NarratorPlayer(
    private val narrator: Narrator,
    private val book: StateFlow<Book?>,
    private val scope: CoroutineScope,
    /** beta6: segundos dos botões de voltar e avançar (os mesmos do Player) */
    private val skipSec: () -> Int = { com.hubwise.books.domain.DEFAULT_SKIP },
) : SimpleBasePlayer(Looper.getMainLooper()) {

    init {
        // qualquer mudança no livro ou na leitura atualiza notificação e tela de bloqueio
        scope.launch(Dispatchers.Main) {
            // UX 2.0: e a troca de capa também (notificação com a capa nova)
            combine(book, narrator.state, com.hubwise.books.ui.components.Covers.version) { _, _, v -> v }.collect { v ->
                // A8: capa ou texto mudou (reimportação): o "tem texto?" é lido de novo
                if (v != lastCoversVersion) { textCache = null; lastCoversVersion = v }
                invalidateState()
            }
        }
    }

    /** beta6: pede ao Android para reler o estado (ex.: o tempo de voltar/avançar mudou no Perfil) */
    fun refresh() = invalidateState()

    override fun getState(): State {
        val b = book.value
        if (b == null || b.chapters.isEmpty() || !hasText(b)) {
            return State.Builder().setAvailableCommands(Player.Commands.EMPTY).setPlaybackState(Player.STATE_IDLE).build()
        }
        val st = narrator.state.value
        val mine = st.bookId == b.id
        val phase = if (mine) st.phase else NarratorPhase.IDLE
        val chapter = (if (mine && phase != NarratorPhase.IDLE && phase != NarratorPhase.ERROR) st.chapterIndex else b.position.chapterIndex)
            .coerceIn(0, b.chapters.size - 1)
        val playing = phase == NarratorPhase.PLAYING || phase == NarratorPhase.PREPARING
        // sem leitura em andamento: IDLE (o Android não mostra notificação de algo que não tocou)
        val active = playing || phase == NarratorPhase.PAUSED
        val art = runCatching { CoverArtwork.png(b) }.getOrNull()
        val speed = b.speed.coerceAtLeast(0.1f)
        val chapterMs = (b.chapters[chapter].durationSec * 1000L / speed).toLong()
        val heard = narrator.heard()
        val positionMs = when {
            mine && heard != null && heard.bookId == b.id && heard.chapter == st.chapterIndex && st.sentences > 0 &&
                (phase == NarratorPhase.PLAYING || phase == NarratorPhase.PAUSED) ->
                (chapterMs * (heard.fraction.takeUnless { it.isNaN() } ?: ((heard.sentence + heard.within) / st.sentences))).toLong()
            mine && st.sentences > 0 && (phase == NarratorPhase.PLAYING || phase == NarratorPhase.PAUSED) ->
                run {
                    val idx = (st.sentence - 1).coerceAtLeast(0)
                    val within = st.sentenceProgress(android.os.SystemClock.elapsedRealtime())
                    (chapterMs * (narrator.chapterFraction(b.id, st.chapterIndex, idx, within) ?: ((idx + within) / st.sentences))).toLong()
                }
            chapter == b.position.chapterIndex -> (b.position.sec * 1000L / speed).toLong()
            else -> 0L
        }.coerceIn(0, chapterMs)

        val playlist = b.chapters.mapIndexed { i, c ->
            MediaItemData.Builder("${b.id}#$i")
                .setMediaItem(
                    MediaItem.Builder()
                        .setMediaId("${b.id}#$i")
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(b.title)
                                .setArtist(c.fullTitle)
                                .setAlbumTitle(b.title)
                                .setAlbumArtist(b.author)
                                .setTrackNumber(i + 1)
                                .setTotalTrackCount(b.chapters.size)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
                                // só o capítulo atual leva a imagem: 30 capítulos × capa estourariam o limite entre processos
                                .apply { if (art != null && i == chapter) setArtworkData(art, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                                .build(),
                        )
                        .build(),
                )
                .setDurationUs((c.durationSec * 1_000_000L / speed).toLong())
                .setIsSeekable(true)
                .build()
        }

        return State.Builder()
            .setAvailableCommands(COMMANDS)
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(chapter)
            .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(
                when {
                    phase == NarratorPhase.PREPARING -> Player.STATE_BUFFERING
                    active -> Player.STATE_READY
                    else -> Player.STATE_IDLE
                },
            )
            .setContentPositionMs(
                if (phase == NarratorPhase.PLAYING && st.sentenceSec > 0 && st.sentences > 0) {
                    // ritmo da barra: a fatia do capítulo de um trecho, no tempo real desse trecho
                    // beta6: a fatia do trecho é proporcional ao tamanho dele, não igual para todos
                    val share = narrator.sentenceShare(b.id, st.chapterIndex, (st.sentence - 1).coerceAtLeast(0)) ?: (1.0 / st.sentences)
                    PositionSupplier.getExtrapolating(positionMs, ((chapterMs * share) / (st.sentenceSec * 1000)).toFloat().coerceIn(0.2f, 5f))
                }
                else PositionSupplier.getConstant(positionMs),
            )
            .setSeekBackIncrementMs(skipSec() * 1000L)
            .setSeekForwardIncrementMs(skipSec() * 1000L)
            .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE / 2) // ⏮ sempre vai ao capítulo anterior (tratado em handleSeek)
            .build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        val loaded = book.value
        if (loaded != null) {
            applyPlayWhenReady(loaded, playWhenReady)
            return done()
        }
        // app recém-aberto pela notificação: espera o livro carregar do banco antes de tocar
        val result = SettableFuture.create<Unit>()
        scope.launch(Dispatchers.Main) {
            withTimeoutOrNull(5_000) { book.filterNotNull().first() }?.let { applyPlayWhenReady(it, playWhenReady) }
            result.set(Unit)
        }
        return result
    }

    private fun applyPlayWhenReady(b: Book, playWhenReady: Boolean) {
        val st = narrator.state.value
        val mine = st.bookId == b.id
        if (!playWhenReady) {
            narrator.pause()
            return
        }
        when {
            mine && st.phase == NarratorPhase.PAUSED -> narrator.resume()
            // já tocando ou preparando: um segundo "tocar" (fone, duplo toque) não recomeça
            mine && (st.phase == NarratorPhase.PLAYING || st.phase == NarratorPhase.PREPARING) -> Unit
            b.completed -> narrator.playChapter(b, 0)
            else -> narrator.play(b)
        }
    }

    override fun handlePrepare(): ListenableFuture<*> = done()

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val b = book.value ?: return done()
        val st = narrator.state.value
        val playing = st.bookId == b.id && (st.phase == NarratorPhase.PLAYING || st.phase == NarratorPhase.PREPARING)
        val current = currentMediaItemIndex
        when (seekCommand) {
            Player.COMMAND_SEEK_BACK -> narrator.seekBy(b, -skipSec())
            Player.COMMAND_SEEK_FORWARD -> narrator.seekBy(b, skipSec())
            // ⏮ do fone e da notificação: sempre o capítulo anterior, igual ao ◀ do app
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> {
                val prev = (current - 1).coerceAtLeast(0)
                if (playing) narrator.playChapter(b, prev) else narrator.seekToFraction(b, prev, 0f)
            }
            else -> {
                val index = if (mediaItemIndex == C.INDEX_UNSET) current else mediaItemIndex.coerceIn(0, b.chapters.size - 1)
                val durMs = (b.chapters[index].durationSec * 1000f / b.speed.coerceAtLeast(0.1f)).coerceAtLeast(1f)
                val fraction = if (positionMs == C.TIME_UNSET) 0f else (positionMs.toFloat() / durMs).coerceIn(0f, 1f)
                if (index != current && fraction == 0f && playing) narrator.playChapter(b, index)
                else narrator.seekToFraction(b, index, fraction)
            }
        }
        return done()
    }

    override fun handleStop(): ListenableFuture<*> {
        narrator.pause()
        return done()
    }

    /** olha o disco uma vez por livro (getState roda a cada mudança) */
    private var textCache: Pair<String, Boolean>? = null
    private var lastCoversVersion = -1
    private fun hasText(b: Book): Boolean =
        textCache?.takeIf { it.first == b.id }?.second ?: narrator.hasText(b).also { textCache = b.id to it }

    private fun done(): ListenableFuture<*> = Futures.immediateVoidFuture()

    companion object {
        private val COMMANDS = Player.Commands.Builder().addAll(
            Player.COMMAND_PLAY_PAUSE,
            Player.COMMAND_PREPARE,
            Player.COMMAND_STOP,
            Player.COMMAND_SEEK_BACK,
            Player.COMMAND_SEEK_FORWARD,
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
            Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
            Player.COMMAND_GET_TIMELINE,
            Player.COMMAND_GET_METADATA,
        ).build()
    }
}
