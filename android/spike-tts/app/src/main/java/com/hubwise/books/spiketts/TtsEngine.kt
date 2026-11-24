package com.hubwise.books.spiketts

import android.util.Log
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File

class TtsException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

data class ResultadoCarga(val cargaNs: Long, val taxaAmostragemHz: Int, val numFalantes: Int)

/**
 * @property primeiroTrechoNanoTime instante (System.nanoTime) em que o primeiro trecho de
 *   áudio ficou pronto, ou nulo se o callback não foi chamado.
 */
class ResultadoGeracao(
    val amostras: FloatArray,
    val taxaAmostragemHz: Int,
    val geracaoNs: Long,
    val primeiroTrechoNanoTime: Long?,
)

/**
 * Único ponto do app que usa a API do sherpa-onnx v1.13.8 (design, seções 3.5 e 8.1).
 * Não é thread-safe: o ViewModel chama tudo sob um Mutex, fora da thread principal.
 */
class TtsEngine {

    private var tts: OfflineTts? = null

    var vozCarregada: Voice? = null
        private set
    var threadsCarregadas: Int = 0
        private set

    fun estaCarregado(voz: Voice, threads: Int): Boolean =
        tts != null && vozCarregada?.id == voz.id && threadsCarregadas == threads

    /** Libera o modelo atual (se houver) e carrega o novo, medindo o tempo de carga. */
    fun carregar(voz: Voice, pasta: File, threads: Int): ResultadoCarga {
        liberar()
        val config = montarConfig(voz, pasta, threads)

        val t0 = System.nanoTime()
        val novo = try {
            OfflineTts(assetManager = null, config = config)
        } catch (e: UnsatisfiedLinkError) {
            throw TtsException(
                "Não foi possível carregar a biblioteca nativa do sherpa-onnx. " +
                    "O aparelho precisa ser arm64-v8a.", e,
            )
        } catch (e: IllegalArgumentException) {
            throw TtsException(
                "O sherpa-onnx recusou a configuração de \"${voz.rotulo}\". " +
                    "Veja a mensagem do sherpa-onnx no Logcat.", e,
            )
        }
        val cargaNs = System.nanoTime() - t0

        val numFalantes = novo.numSpeakers()
        if (numFalantes > 0 && voz.speakerId >= numFalantes) {
            novo.release()
            throw TtsException(
                "\"${voz.rotulo}\" pede o falante ${voz.speakerId}, mas o modelo tem só $numFalantes.",
            )
        }

        tts = novo
        vozCarregada = voz
        threadsCarregadas = threads
        return ResultadoCarga(cargaNs, novo.sampleRate(), numFalantes)
    }

    /**
     * Gera o áudio com velocidade 1.0 (Requisito 3.15), usando a geração com callback para
     * registrar o instante do primeiro trecho (Requisito 3.14). O callback não toca nada.
     */
    fun gerar(texto: String, speakerId: Int): ResultadoGeracao {
        val motor = tts ?: throw TtsException("Nenhum modelo carregado.")
        val callback = CallbackDeTrechos()

        val t0 = System.nanoTime()
        val audio = motor.generateWithCallback(
            text = texto,
            sid = speakerId,
            speed = VELOCIDADE,
            callback = callback,
        )
        val geracaoNs = System.nanoTime() - t0

        // A biblioteca devolve o áudio completo. Se por algum motivo devolver menos do que
        // chegou pelo callback, usa o que foi acumulado.
        val amostras = if (audio.samples.size >= callback.totalAmostras) {
            audio.samples
        } else {
            Log.w(TAG, "retorno com ${audio.samples.size} amostras; callback com ${callback.totalAmostras}")
            callback.juntar()
        }
        if (amostras.isEmpty()) {
            throw TtsException("O sherpa-onnx não gerou áudio para este texto. Veja o Logcat.")
        }
        return ResultadoGeracao(amostras, audio.sampleRate, geracaoNs, callback.primeiroNanoTime)
    }

    fun liberar() {
        tts?.release()
        tts = null
        vozCarregada = null
        threadsCarregadas = 0
    }

    private fun montarConfig(voz: Voice, pasta: File, threads: Int): OfflineTtsConfig {
        fun caminho(nome: String) = File(pasta, nome).absolutePath
        val espeak = caminho(Voice.PASTA_ESPEAK)

        val modelo = when (voz.tipo) {
            TipoModelo.PIPER_VITS -> OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(
                    model = caminho(voz.arquivoModelo),
                    tokens = caminho(Voice.ARQUIVO_TOKENS),
                    dataDir = espeak,
                ),
                numThreads = threads,
                debug = false,
                provider = "cpu",
            )
            TipoModelo.KOKORO -> OfflineTtsModelConfig(
                kokoro = OfflineTtsKokoroModelConfig(
                    model = caminho(voz.arquivoModelo),
                    voices = caminho(Voice.ARQUIVO_VOICES),
                    tokens = caminho(Voice.ARQUIVO_TOKENS),
                    dataDir = espeak,
                    lang = voz.lang,
                ),
                numThreads = threads,
                debug = false,
                provider = "cpu",
            )
        }
        return OfflineTtsConfig(model = modelo)
    }

    /**
     * Callback da geração. É uma classe explícita, e não um lambda, de propósito:
     * o código nativo procura o método `invoke([F)Ljava/lang/Integer;`. Com Kotlin 2.x,
     * lambdas são gerados via invokedynamic e não têm esse método tipado. [a confirmar no aparelho]
     *
     * O código nativo chama o callback na mesma thread da geração, um trecho por frase.
     * Retornar 1 continua; 0 interrompe.
     */
    private class CallbackDeTrechos : (FloatArray) -> Int {
        var primeiroNanoTime: Long? = null
            private set
        var totalAmostras: Int = 0
            private set
        private val trechos = ArrayList<FloatArray>()

        override fun invoke(samples: FloatArray): Int {
            if (primeiroNanoTime == null) primeiroNanoTime = System.nanoTime()
            trechos.add(samples.copyOf())
            totalAmostras += samples.size
            return CONTINUAR
        }

        fun juntar(): FloatArray {
            val saida = FloatArray(totalAmostras)
            var pos = 0
            for (t in trechos) {
                t.copyInto(saida, pos)
                pos += t.size
            }
            return saida
        }
    }

    companion object {
        const val VELOCIDADE = 1.0f
        private const val CONTINUAR = 1
        private const val TAG = "SpikeTTS"
    }
}
