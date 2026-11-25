package com.hubwise.books.narration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.InputStream

class VoiceInstallerTest {
    @get:Rule val tmp = TemporaryFolder()

    /** uma "voz" de mentira: dois arquivos e uma pasta */
    private val files = mapOf(
        "modelo.onnx" to "pesos",
        "tokens.txt" to "a b c",
        "espeak-ng-data/phontab" to "fonemas",
    )

    private inner class Fake : VoiceSource {
        var opened = 0
        override fun list(path: String): List<String> {
            val prefix = if (path.isEmpty()) "" else "$path/"
            if (files.containsKey(path)) return emptyList()
            return files.keys.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix).substringBefore('/') }.distinct()
        }
        override fun open(path: String): InputStream { opened++; return files.getValue(path).byteInputStream() }
    }

    private fun installer(src: VoiceSource, version: String = "v1", free: Long = Long.MAX_VALUE) =
        VoiceInstaller(src, File(tmp.root, "vozes/piper"), version, sizeMb = 80, freeBytes = { free })

    @Test fun copia_tudo_na_primeira_vez_com_progresso() {
        val progress = ArrayList<Float>()
        val inst = installer(Fake())
        assertFalse(inst.isReady())
        inst.ensure { progress += it }
        assertTrue(inst.isReady())
        assertEquals("fonemas", File(inst.dir, "espeak-ng-data/phontab").readText())
        assertEquals("pesos", File(inst.dir, "modelo.onnx").readText())
        assertEquals(1f, progress.last())
        assertFalse(File(tmp.root, "vozes/piper.tmp").exists())
    }

    @Test fun segunda_vez_nao_copia_de_novo() {
        val src = Fake()
        installer(src).ensure()
        val antes = src.opened
        installer(src).ensure()
        assertEquals(antes, src.opened)
    }

    @Test fun versao_nova_da_voz_copia_de_novo() {
        val src = Fake()
        installer(src, "v1").ensure()
        val antes = src.opened
        installer(src, "v2").ensure()
        assertTrue(src.opened > antes)
        assertTrue(installer(src, "v2").isReady())
    }

    @Test(expected = NotEnoughSpaceException::class)
    fun sem_espaco_avisa() {
        installer(Fake(), free = 10L * 1024 * 1024).ensure()
    }

    @Test fun copia_interrompida_nao_vale() {
        val quebrada = object : VoiceSource by Fake() {
            override fun open(path: String): InputStream =
                if (path == "tokens.txt") throw java.io.IOException("falhou") else files.getValue(path).byteInputStream()
        }
        val inst = installer(quebrada)
        runCatching { inst.ensure() }
        assertFalse(inst.isReady())
        assertFalse(inst.dir.exists())
    }
}
