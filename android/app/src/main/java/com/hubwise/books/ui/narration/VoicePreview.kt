package com.hubwise.books.ui.narration

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.Voices

/*
 * Prévia das vozes (samplePlayer.ts do protótipo): toca a amostra gravada
 * com o próprio motor da voz, na velocidade escolhida SEM mudar o tom
 * (PlaybackParams faz o "esticar" do áudio). Uma prévia por vez.
 * Pede o foco de áudio "curto": outro app (música) abaixa o volume enquanto
 * a prévia toca e volta depois.
 */
class VoicePreviewPlayer(private val context: Context) {
    /** voz tocando agora (null = nenhuma); a tela observa para mostrar ▶ ou ■ */
    var playing by mutableStateOf<VoiceId?>(null)
        private set

    private var player: MediaPlayer? = null
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    fun toggle(voice: VoiceId, speed: Float) {
        if (playing == voice) return stop()
        stop()
        val mp = MediaPlayer.create(context, Voices.of(voice).sampleRes, attributes, audio.generateAudioSessionId()) ?: return
        player = mp // guardado logo: se algo abaixo falhar, o stop() libera
        try {
            mp.playbackParams = PlaybackParams().setSpeed(speed).setPitch(1f)
            mp.setOnCompletionListener { stop() }
            mp.setOnErrorListener { _, _, _ -> stop(); true }
            audio.requestAudioFocus(focus)
            mp.start()
            playing = voice
        } catch (e: Exception) {
            // aparelho sem suporte a algum recurso de áudio: a prévia só não toca
            stop()
        }
    }

    fun stop() {
        player?.runCatching { stop() }
        player?.runCatching { release() }
        player = null
        if (playing != null) audio.abandonAudioFocusRequest(focus)
        playing = null
    }
}

/**
 * Cria o player da prévia ligado à tela: a prévia para ao sair da tela
 * e também ao minimizar o app.
 */
@Composable
fun rememberVoicePreview(): VoicePreviewPlayer {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = remember { VoicePreviewPlayer(context.applicationContext) }
    DisposableEffect(preview, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) preview.stop() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            preview.stop()
        }
    }
    return preview
}
