package com.hubwise.books.spiketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunStatsTest {

    /** Áudio de 10 s a 22050 Hz; o RTF é controlado pelo tempo de geração. */
    private fun exec(n: Int, rtf: Double, pico: Long = 200, primeiroMs: Long? = 1000) = RunMetrics(
        vozId = "piper-cadu",
        threads = 1,
        exec = n,
        cargaNs = if (n == 1) 2_000_000_000L else null,
        geracaoNs = Math.round(rtf * 10_000_000_000.0),
        numAmostras = 220_500,
        taxaAmostragemHz = 22_050,
        memMb = 180,
        memPicoMb = pico,
        primeiroAudioNs = primeiroMs?.let { it * 1_000_000L },
        chars = 586,
    )

    @Test
    fun semMedidasDevolveNulo() {
        assertNull(RunStats.calcular(emptyList()))
        assertNull(RunStats.calcular(listOf(exec(1, 0.5))))
    }

    @Test
    fun ignoraAquecimentoEExtras() {
        val stats = RunStats.calcular(
            listOf(exec(1, 0.50), exec(2, 0.10), exec(3, 0.20), exec(4, 0.30), exec(5, 0.90)),
        )!!
        assertEquals(3, stats.medidas)
        assertTrue(stats.completa)
        assertEquals(0.20, stats.rtfMedio, 1e-9)
        assertEquals(0.30, stats.rtfPior, 1e-9)
    }

    @Test
    fun picoDeMemoriaEOMaiorDasMedidas() {
        val stats = RunStats.calcular(
            listOf(exec(1, 0.5, pico = 999), exec(2, 0.1, pico = 210), exec(3, 0.1, pico = 260)),
        )!!
        assertEquals(260L, stats.memPicoMb)
        assertEquals(180L, stats.memMb)
        assertFalse(stats.completa)
    }

    @Test
    fun primeiroAudioMedio() {
        val stats = RunStats.calcular(
            listOf(exec(2, 0.1, primeiroMs = 900), exec(3, 0.1, primeiroMs = 1000), exec(4, 0.1, primeiroMs = 1100)),
        )!!
        assertEquals(1000L, stats.primeiroAudioMsMedio)
    }

    @Test
    fun primeiroAudioNaoSuportado() {
        val stats = RunStats.calcular(listOf(exec(2, 0.1, primeiroMs = null)))!!
        assertNull(stats.primeiroAudioMsMedio)
        assertTrue(stats.linhaResumo("piper-cadu", 1).contains("primeiro_audio_ms_medio=nao_suportado"))
    }

    @Test
    fun linhaDeResumo() {
        val stats = RunStats.calcular(listOf(exec(2, 0.10), exec(3, 0.20), exec(4, 0.30)))!!
        assertEquals(
            "RESUMO voz=piper-cadu threads=1 medidas=3 rtf_medio=0.20 rtf_pior=0.30 mem_mb=180 " +
                "mem_pico_mb=200 primeiro_audio_ms_medio=1000",
            stats.linhaResumo("piper-cadu", 1),
        )
    }
}
