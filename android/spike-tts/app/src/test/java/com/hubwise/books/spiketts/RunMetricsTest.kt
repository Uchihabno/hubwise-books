package com.hubwise.books.spiketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunMetricsTest {

    private fun metrica(
        cargaNs: Long? = 1_234_000_000L,
        geracaoNs: Long = 1_500_000_000L,
        numAmostras: Int = 220_500,
        taxa: Int = 22_050,
        primeiroAudioNs: Long? = 900_000_000L,
        exec: Int = 2,
    ) = RunMetrics(
        vozId = "piper-faber",
        threads = 2,
        exec = exec,
        cargaNs = cargaNs,
        geracaoNs = geracaoNs,
        numAmostras = numAmostras,
        taxaAmostragemHz = taxa,
        memMb = 210,
        memPicoMb = 265,
        primeiroAudioNs = primeiroAudioNs,
        chars = 586,
    )

    @Test
    fun duracaoDoAudioUsaAmostrasETaxa22050() {
        assertEquals(10.0, metrica().audioSegundos, 1e-9)
    }

    @Test
    fun duracaoDoAudioUsaAmostrasETaxa24000() {
        assertEquals(10.0, metrica(numAmostras = 240_000, taxa = 24_000).audioSegundos, 1e-9)
    }

    @Test
    fun rtfEGeracaoDivididaPelaDuracao() {
        assertEquals(0.15, metrica().rtf, 1e-9)
    }

    @Test
    fun rtfSemAudioENaN() {
        assertTrue(metrica(numAmostras = 0).rtf.isNaN())
    }

    @Test
    fun linhaDeLogTemFormatoEstavel() {
        assertEquals(
            "voz=piper-faber threads=2 exec=2 carga_ms=1234 geracao_ms=1500 audio_s=10.00 " +
                "rtf=0.15 mem_mb=210 mem_pico_mb=265 primeiro_audio_ms=900 sr_hz=22050 chars=586",
            metrica().linhaLog(),
        )
    }

    @Test
    fun linhaDeLogComModeloReutilizadoESemCallback() {
        val linha = metrica(cargaNs = null, primeiroAudioNs = null).linhaLog()
        assertTrue(linha.contains("carga_ms=reutilizado"))
        assertTrue(linha.contains("primeiro_audio_ms=nao_suportado"))
    }

    @Test
    fun conversaoDeNanossegundosArredonda() {
        assertEquals(2L, RunMetrics.nsParaMs(1_500_000L))
        assertEquals(1L, RunMetrics.nsParaMs(1_499_999L))
    }

    @Test
    fun execucaoUmEAquecimento() {
        assertTrue(metrica(exec = 1).aquecimento)
        assertFalse(metrica(exec = 2).aquecimento)
    }

    @Test
    fun linhaDeErroTrocaAspas() {
        assertEquals(
            "voz=kokoro-pm_santa threads=4 erro=\"falhou em 'x'\"",
            RunMetrics.linhaErro("kokoro-pm_santa", 4, "falhou em \"x\""),
        )
    }
}
