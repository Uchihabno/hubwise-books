package com.hubwise.books.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PronunciationStatsTest {
    private val p = Pronouncer(
        listOf(
            PronunciationRule("Wax", "Uéks"),
            PronunciationRule("Wayne", "Uêin"),
            PronunciationRule("Wax Ladrian", "Uéks Ládrian"),
            PronunciationRule("  ", "nada"), // vazio é ignorado
        ),
    )

    @Test fun troca_palavra_inteira_sem_diferenciar_maiusculas() {
        assertEquals("Uéks e Uêin chegaram.", p.apply("Wax e Wayne chegaram."))
        assertEquals("— Uéks! gritou Uêin.", p.apply("— WAX! gritou wayne."))
        // não troca dentro de outra palavra
        assertEquals("Waxillium e Waynewright", p.apply("Waxillium e Waynewright"))
        // a mais longa ganha
        assertEquals("Uéks Ládrian, o vigilante.", p.apply("Wax Ladrian, o vigilante."))
    }

    @Test fun acentos_contam_como_letra_na_fronteira() {
        val q = Pronouncer(listOf(PronunciationRule("Elendel", "Élendel")))
        assertEquals("em Élendel.", q.apply("em Elendel."))
        assertEquals("Elendelá", q.apply("Elendelá"))
        assertEquals("texto sem regras", Pronouncer.NONE.apply("texto sem regras"))
    }

    @Test fun acentos_decompostos_e_espacos_duplos_tambem_casam() {
        val q = Pronouncer(listOf(PronunciationRule("Wax  Ladrian", "Uéks Ládrian"), PronunciationRule("Élendel", "Élendél")))
        assertEquals("Uéks Ládrian", q.apply("Wax Ladrian"))
        // "É" decomposto (E + acento), como alguns EPUBs trazem
        assertEquals("em Élendél", q.apply("em E\u0301lendel"))
    }

    @Test fun caracteres_especiais_na_palavra_nao_quebram() {
        val q = Pronouncer(listOf(PronunciationRule("C++", "cê mais mais"), PronunciationRule("a.b", "a ponto b")))
        assertEquals("uso cê mais mais e a ponto b", q.apply("uso C++ e a.b"))
    }

    private fun book(id: String, completed: Boolean = false, ch: Int = 0, sec: Int = 0) =
        com.hubwise.books.data.DemoBooks.all.first().copy(id = id, completed = completed, position = Position(ch, sec))

    @Test fun estatisticas_de_tempo_sequencia_e_livros() {
        val hoje = LocalDate.of(2026, 11, 26)
        val dias = mapOf(
            hoje to 1_800,
            hoje.minusDays(1) to 600,
            hoje.minusDays(2) to 30, // menos de 1 minuto: não conta para a sequência
            hoje.minusDays(3) to 3_600,
            hoje.minusDays(10) to 7_200,
        )
        val livros = listOf(book("a", completed = true), book("b", ch = 2), book("c"), book("d", sec = 40))
        val s = StatsRules.compute(dias, livros, hoje)
        assertEquals(1_800, s.todaySec)
        assertEquals(1_800 + 600 + 30 + 3_600, s.weekSec)
        assertEquals(1_800 + 600 + 30 + 3_600 + 7_200, s.totalSec)
        assertEquals(7, s.last7.size)
        assertEquals(hoje, s.last7.last().first)
        assertEquals(2, s.streakDays)
        assertEquals(1, s.booksCompleted)
        assertEquals(2, s.booksInProgress)
        assertEquals(4, s.booksTotal)
    }

    @Test fun hoje_sem_ouvir_nao_quebra_a_sequencia() {
        val hoje = LocalDate.of(2026, 11, 26)
        val s = StatsRules.compute(mapOf(hoje.minusDays(1) to 120, hoje.minusDays(2) to 90), emptyList(), hoje)
        assertEquals(2, s.streakDays)
        assertEquals(0, StatsRules.compute(mapOf(hoje.minusDays(2) to 600), emptyList(), hoje).streakDays)
    }
}
