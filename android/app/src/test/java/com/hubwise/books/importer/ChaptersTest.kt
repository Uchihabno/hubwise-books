package com.hubwise.books.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChaptersTest {
    private fun para(n: Int, word: String = "palavra") = List(n) { word }.joinToString(" ")

    @Test fun separa_por_titulos_de_capitulo() {
        val text = "Folha de rosto\n\nCAPÍTULO I\n\n${para(40)}\n\nCapítulo 2 – A volta\n\n${para(50)}\n\nParte III\n\n${para(35)}"
        val ch = Chapters.split(text)
        assertEquals(listOf("CAPÍTULO I", "Capítulo 2 – A volta", "Parte III"), ch.map { it.title })
        assertEquals(50, Chapters.wordCount(ch[1].text))
    }

    @Test fun separa_por_numeros_romanos_sozinhos() {
        val text = "I\n\n${para(40)}\n\nII\n\n${para(40)}\n\nIII\n\n${para(40)}"
        assertEquals(listOf("I", "II", "III"), Chapters.split(text).map { it.title })
    }

    @Test fun descarta_sumario_e_trechos_curtos() {
        // sumário no início repete os títulos sem texto: esses "capítulos" vazios somem
        val text = "Capítulo 1\nCapítulo 2\n\nCapítulo 1\n\n${para(40)}\n\nCapítulo 2\n\n${para(40)}"
        val ch = Chapters.split(text)
        assertEquals(2, ch.size)
        assertTrue(ch.all { Chapters.wordCount(it.text) == 40 })
    }

    @Test fun sem_titulos_divide_por_tamanho() {
        val paragraphs = List(8) { para(1000) }.joinToString("\n\n")
        val ch = Chapters.split(paragraphs)
        assertEquals(listOf("Parte 1", "Parte 2", "Parte 3"), ch.map { it.title }) // 3.000 palavras por parte
        assertEquals(8000, ch.sumOf { Chapters.wordCount(it.text) })
    }

    @Test fun texto_curto_sem_titulo_vira_um_capitulo() {
        assertEquals(listOf("Texto completo"), Chapters.split(para(12)).map { it.title })
    }

    @Test fun prefacio_longo_vira_inicio() {
        val text = "${para(250)}\n\nCapítulo 1\n\n${para(40)}\n\nCapítulo 2\n\n${para(40)}"
        assertEquals("Início", Chapters.split(text).first().title)
    }

    @Test fun estimativas() {
        assertEquals(60, Chapters.estimateSec(para(150))) // 150 palavras = 1 min em 1x
        assertEquals(1, Chapters.estimateSec("oi"))
        assertEquals(0, Chapters.estimateSec("   "))
        assertEquals(2, Chapters.estimatePages(251))
    }

    @Test fun limpeza_e_linhas_de_pdf() {
        assertEquals("a\n\nb", Chapters.clean("\uFEFFa  \r\n\r\n\r\n\r\nb"))
        assertEquals("uma palavra quebrada continua\n\nnovo parágrafo", Chapters.joinPdfLines("uma pala-\nvra quebrada\ncontinua\n\nnovo parágrafo"))
    }
}
