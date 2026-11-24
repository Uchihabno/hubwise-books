package com.hubwise.books.spiketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelLocatorTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val faber = Vozes.todas.first { it.id == "piper-faber" }
    private val kokoroInt8 = Vozes.todas.first { it.id == "kokoro-pm_santa-int8" }

    private fun criarArquivos(pasta: File, arquivos: List<String>) {
        arquivos.forEach { nome ->
            val f = File(pasta, nome)
            f.parentFile?.mkdirs()
            f.writeText("x")
        }
    }

    @Test
    fun criaPastaDeModelos() {
        val locator = ModelLocator(File(tmp.root, "modelos"))
        assertTrue(locator.garantirPasta())
        assertTrue(locator.pastaModelos.isDirectory)
    }

    @Test
    fun pastaDaVozAusente() {
        val locator = ModelLocator(tmp.newFolder("modelos"))
        val r = locator.verificar(faber)
        assertTrue(r is VerificacaoModelo.PastaAusente)
        r as VerificacaoModelo.PastaAusente
        assertTrue(r.caminhoEsperado.endsWith("piper-faber"))
        assertTrue(r.mensagem(faber)!!.contains("piper-faber"))
    }

    @Test
    fun arquivoFaltando() {
        val locator = ModelLocator(tmp.newFolder("modelos"))
        val pasta = locator.pastaDaVoz(faber)
        criarArquivos(pasta, faber.arquivosObrigatorios - "tokens.txt")
        val r = locator.verificar(faber)
        assertTrue(r is VerificacaoModelo.ArquivosFaltando)
        assertEquals(listOf("tokens.txt"), (r as VerificacaoModelo.ArquivosFaltando).arquivos)
    }

    @Test
    fun tudoPresente() {
        val locator = ModelLocator(tmp.newFolder("modelos"))
        criarArquivos(locator.pastaDaVoz(kokoroInt8), kokoroInt8.arquivosObrigatorios)
        assertTrue(locator.verificar(kokoroInt8) is VerificacaoModelo.Pronto)
    }

    @Test
    fun kokoroExigeVoicesEEspeak() {
        val obrigatorios = kokoroInt8.arquivosObrigatorios
        assertTrue("model.int8.onnx" in obrigatorios)
        assertTrue("voices.bin" in obrigatorios)
        assertTrue("espeak-ng-data/phontab" in obrigatorios)
    }

    @Test
    fun catalogoTemQuatroVozesEPmSanta44() {
        assertEquals(4, Vozes.todas.size)
        assertEquals("Kokoro pm_santa (int8)", Vozes.todas.last().rotulo)
        Vozes.todas.filter { it.tipo == TipoModelo.KOKORO }.forEach {
            assertEquals(44, it.speakerId)
            assertEquals("pt-br", it.lang)
        }
    }
}
