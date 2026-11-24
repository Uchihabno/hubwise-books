package com.hubwise.books.spiketts

import java.util.Locale

/**
 * Média e pior caso das execuções medidas de uma combinação voz × threads
 * (Requisito 3.10 e 3.11). Entram só as execuções 2, 3 e 4. A 1 é aquecimento,
 * e as de número 5 em diante são extras.
 */
data class RunStats(
    val medidas: Int,
    val rtfMedio: Double,
    val rtfPior: Double,
    val memMb: Long,
    val memPicoMb: Long,
    val primeiroAudioMsMedio: Long?,
) {
    val completa: Boolean get() = medidas == TOTAL_MEDIDAS

    fun linhaResumo(vozId: String, threads: Int): String = String.format(
        Locale.US,
        "RESUMO voz=%s threads=%d medidas=%d rtf_medio=%.2f rtf_pior=%.2f mem_mb=%d " +
            "mem_pico_mb=%d primeiro_audio_ms_medio=%s",
        vozId,
        threads,
        medidas,
        rtfMedio,
        rtfPior,
        memMb,
        memPicoMb,
        primeiroAudioMsMedio?.toString() ?: RunMetrics.NAO_SUPORTADO,
    )

    companion object {
        const val PRIMEIRA_MEDIDA = 2
        const val ULTIMA_MEDIDA = 4
        const val TOTAL_MEDIDAS = ULTIMA_MEDIDA - PRIMEIRA_MEDIDA + 1

        fun ehMedida(exec: Int): Boolean = exec in PRIMEIRA_MEDIDA..ULTIMA_MEDIDA

        /** Devolve nulo enquanto não houver nenhuma execução medida. */
        fun calcular(execucoes: List<RunMetrics>): RunStats? {
            val medidas = execucoes.filter { ehMedida(it.exec) }
            if (medidas.isEmpty()) return null

            val primeiros = medidas.map { it.primeiroAudioMs }
            val primeiroMedio = if (primeiros.all { it != null }) {
                Math.round(primeiros.filterNotNull().average())
            } else {
                null
            }

            return RunStats(
                medidas = medidas.size,
                rtfMedio = medidas.map { it.rtf }.average(),
                rtfPior = medidas.maxOf { it.rtf },
                memMb = medidas.maxOf { it.memMb },
                memPicoMb = medidas.maxOf { it.memPicoMb },
                primeiroAudioMsMedio = primeiroMedio,
            )
        }
    }
}
