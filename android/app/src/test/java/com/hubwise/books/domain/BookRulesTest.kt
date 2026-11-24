package com.hubwise.books.domain

import com.hubwise.books.data.DemoBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regras portadas do protótipo (selectors.ts / format.ts) — mesmos resultados. */
class BookRulesTest {
    private val dom = DemoBooks.all.first { it.id == "dom-casmurro" }
    private val alienista = DemoBooks.all.first { it.id == "o-alienista" }
    private val metamorfose = DemoBooks.all.first { it.id == "a-metamorfose" }
    private val memorias = DemoBooks.all.first { it.id == "memorias-postumas" }

    @Test fun livros_de_exemplo_iguais_ao_prototipo() {
        assertEquals(4, DemoBooks.all.size)
        assertEquals(listOf(10, 13, 3, 8), DemoBooks.all.map { it.chapters.size })
        val ids = DemoBooks.all.flatMap { b -> b.chapters.map { it.id } }
        assertEquals("ids de capítulo únicos", ids.size, ids.toSet().size)
        DemoBooks.all.forEach { b -> assertTrue(b.position.chapterIndex in b.chapters.indices) }
    }

    @Test fun tempo_total_e_ouvido() {
        // Dom Casmurro: 4:10 + 7:35 + 9:20 (= 21:05 antes do cap. IV) + 2:30 no IV
        assertEquals(21 * 60 + 5 + 150, dom.listenedSec)
        assertEquals(dom.chapters.sumOf { it.durationSec }, dom.totalSec)
        assertEquals(dom.totalSec - dom.listenedSec, dom.remainingSec)
    }

    @Test fun livro_concluido_conta_como_tudo_ouvido() {
        assertEquals(metamorfose.totalSec, metamorfose.listenedSec)
        assertEquals(1f, metamorfose.progress)
        assertEquals(0, metamorfose.remainingSec)
    }

    @Test fun rotulos_de_situacao() {
        assertEquals("Concluído", metamorfose.statusLabel)
        assertEquals("Aguardando narração", memorias.statusLabel)
        assertEquals("Não iniciado", alienista.copy(position = Position(0, 0)).statusLabel)
        assertEquals("32% ouvido", dom.statusLabel) // 1.415 s de 4.355 s
    }

    @Test fun arredondamento_igual_ao_prototipo() {
        // 53 s de 200 s = 26,5% → o protótipo (Math.round) mostra 27%
        val b = dom.copy(chapters = listOf(Chapter("x", "x", 200)), position = Position(0, 53), completed = false)
        assertEquals("27% ouvido", b.statusLabel)
    }

    @Test fun progresso_nunca_passa_de_100_por_cento() {
        val estranho = dom.copy(position = Position(9, 99_999))
        assertEquals(1f, estranho.progress)
        assertEquals(0, estranho.remainingSec)
    }

    @Test fun livro_sem_capitulos_nao_divide_por_zero() {
        val vazio = dom.copy(chapters = emptyList(), position = Position(0, 0))
        assertEquals(0f, vazio.progress)
        assertFalse(vazio.isStarted)
    }

    @Test fun continue_ouvindo_so_comecados_nao_concluidos_com_narracao_mais_recente_primeiro() {
        assertEquals(listOf("dom-casmurro", "o-alienista"), continueListening(DemoBooks.all).map { it.id })
        val nuncaTocado = dom.copy(id = "x", lastPlayedAt = null)
        assertFalse(continueListening(listOf(nuncaTocado)).any())
    }

    @Test fun formatacao_de_duracao_igual_ao_prototipo() {
        assertEquals("0min", formatDuration(0))
        assertEquals("menos de 1 min", formatDuration(30))
        assertEquals("10min", formatDuration(600))
        assertEquals("1h 30min", formatDuration(5400))
        assertEquals("2h", formatDuration(7200))
        assertEquals("2min", formatDuration(90)) // 1,5 min arredonda para cima, como Math.round
    }
}
