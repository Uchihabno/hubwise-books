package com.hubwise.books.ui.narration

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.Voices

/*
 * Prévia das vozes (samplePlayer.ts do protótipo): toca a amostra gravada
 * com o próprio motor da voz, na velocidade escolhida SEM mudar o tom
 * (PlaybackParams faz o "esticar" do áudio). Uma prévia por vez.
 */
class VoicePreviewPlayer(private val context: Context) {
    /** voz tocando agora (null = nenhuma); a tela observa para mostrar ▶ ou ⏹ */
    var playing by mutableStateOf<VoiceId?>(null)
        private set

    private var player: MediaPlayer? = null

    fun toggle(voice: VoiceId, speed: Float) {
        if (playing == voice) return stop()
        stop()
        try {
            val mp = MediaPlayer.create(context, Voices.of(voice).sampleRes) ?: return
            mp.playbackParams = PlaybackParams().setSpeed(speed).setPitch(1f)
            mp.setOnCompletionListener { stop() }
            mp.start()
            player = mp
            playing = voice
        } catch (e: Exception) {
            // aparelho sem suporte a algum recurso de áudio: a prévia só não toca
            stop()
        }
    }

    fun stop() {
        player?.runCatching { stop(); release() }
        player = null
        playing = null
    }
}

/** Cria o player da prévia ligado à tela: ao sair da tela, a prévia para. */
@Composable
fun rememberVoicePreview(): VoicePreviewPlayer {
    val context = LocalContext.current
    val preview = remember { VoicePreviewPlayer(context.applicationContext) }
    DisposableEffect(preview) { onDispose { preview.stop() } }
    return preview
}
