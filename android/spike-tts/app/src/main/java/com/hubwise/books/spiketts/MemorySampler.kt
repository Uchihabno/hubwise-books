package com.hubwise.books.spiketts

import android.os.Debug
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * Mede a memória do processo como PSS total, que inclui a memória nativa onde o modelo
 * fica (Requisito 3.13).
 *
 * O pico é obtido por amostragem a cada [intervaloMs]. Picos mais curtos que o intervalo
 * podem passar despercebidos. A amostragem roda em Dispatchers.Default, fora da thread
 * que gera o áudio. [a confirmar: custo de cada leitura no aparelho]
 */
class MemorySampler(private val intervaloMs: Long = INTERVALO_MS) {

    fun pssAtualMb(): Long {
        val info = Debug.MemoryInfo()
        Debug.getMemoryInfo(info)
        return info.totalPss / 1024L
    }

    /** Começa a amostrar. Faz uma leitura imediata, antes da geração. */
    fun iniciar(escopo: CoroutineScope): Amostragem {
        val pico = AtomicLong(pssAtualMb())
        val job = escopo.launch(Dispatchers.Default) {
            while (isActive) {
                delay(intervaloMs)
                registrar(pico, pssAtualMb())
            }
        }
        return Amostragem(job, pico)
    }

    inner class Amostragem internal constructor(
        private val job: Job,
        private val pico: AtomicLong,
    ) {
        /** Para a amostragem, faz uma última leitura e devolve o pico em MB. */
        suspend fun parar(): Long {
            job.cancelAndJoin()
            registrar(pico, pssAtualMb())
            return pico.get()
        }
    }

    private fun registrar(pico: AtomicLong, valorMb: Long) {
        pico.accumulateAndGet(valorMb) { a, b -> maxOf(a, b) }
    }

    companion object {
        const val INTERVALO_MS = 100L
    }
}
