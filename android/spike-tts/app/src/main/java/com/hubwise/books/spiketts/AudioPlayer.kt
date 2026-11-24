package com.hubwise.books.spiketts

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Toca o áudio gerado, depois que a geração termina (design, decisão D3). O tempo de
 * reprodução não é medido.
 *
 * Usa AudioTrack em MODE_STREAM, e não MODE_STATIC como previa o design: com cerca de
 * 40 s de áudio, o buffer estático passaria de 3 MB, e o MODE_STREAM evita esse limite.
 */
class AudioPlayer {

    suspend fun tocar(amostras: FloatArray, taxaAmostragemHz: Int) = withContext(Dispatchers.IO) {
        if (amostras.isEmpty()) return@withContext

        val formato = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(taxaAmostragemHz)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val minimo = AudioTrack.getMinBufferSize(
            taxaAmostragemHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT,
        )
        val buffer = if (minimo > 0) minimo * 4 else taxaAmostragemHz * 4

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(formato)
            .setBufferSizeInBytes(buffer)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        try {
            track.play()
            var pos = 0
            val bloco = taxaAmostragemHz / 10
            while (pos < amostras.size) {
                ensureActive()
                val n = minOf(bloco, amostras.size - pos)
                val escritas = track.write(amostras, pos, n, AudioTrack.WRITE_BLOCKING)
                if (escritas <= 0) break
                pos += escritas
            }
            // Espera o fim do que já está no buffer antes de liberar, com um limite de
            // tempo para não travar se o AudioTrack parar de avançar.
            val limite = System.nanoTime() + ESPERA_MAXIMA_NS
            while (track.playbackHeadPosition < pos && System.nanoTime() < limite) {
                ensureActive()
                delay(50)
            }
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    private companion object {
        const val ESPERA_MAXIMA_NS = 3_000_000_000L
    }
}
