package com.hubwise.books.narration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** beta6 · o relógio da barra anda pelo tamanho de cada trecho, sem "parar" nas frases longas */
class ChapterClockTest {
    // uma frase curta (10), uma longa (90) e uma média (100): 200 caracteres no total
    private val cum = ChapterClock.cumulative(listOf(10, 90, 100))

    @Test fun somas_acumuladas() {
        assertEquals(listOf(0, 10, 100, 200), cum.toList())
    }

    @Test fun fracao_pesa_pelo_tamanho_da_frase() {
        assertEquals(0f, ChapterClock.fraction(cum, 0, 0f), 1e-6f)
        assertEquals(0.05f, ChapterClock.fraction(cum, 1, 0f), 1e-6f)
        // no meio da frase longa: 10 + 45 = 55 de 200
        assertEquals(0.275f, ChapterClock.fraction(cum, 1, 0.5f), 1e-6f)
        assertEquals(1f, ChapterClock.fraction(cum, 2, 1f), 1e-6f)
    }

    @Test fun relogio_anda_por_igual_ao_longo_do_capitulo() {
        // amostras a cada 10% de cada trecho: o relógio nunca volta e nunca dá saltos maiores que o passo
        var last = -1f
        var biggest = 0f
        for (s in 0..2) for (k in 0..10) {
            val f = ChapterClock.fraction(cum, s, k / 10f)
            assertTrue(f >= last)
            if (last >= 0) biggest = maxOf(biggest, f - last)
            last = f
        }
        // o maior passo é 10% da maior frase (100 de 200 → 5%), não "uma frase inteira de uma vez"
        assertTrue("salto de $biggest", biggest <= 0.05f + 1e-6f)
    }

    @Test fun trecho_na_fracao_e_o_inverso_da_fracao() {
        assertEquals(0, ChapterClock.sentenceAt(cum, 0f))
        assertEquals(0, ChapterClock.sentenceAt(cum, 0.04f))
        assertEquals(1, ChapterClock.sentenceAt(cum, 0.05f))
        assertEquals(1, ChapterClock.sentenceAt(cum, 0.49f))
        assertEquals(2, ChapterClock.sentenceAt(cum, 0.5f))
        assertEquals(2, ChapterClock.sentenceAt(cum, 1f))
        for (s in 0..2) assertEquals(s, ChapterClock.sentenceAt(cum, ChapterClock.fraction(cum, s, 0.3f)))
    }

    @Test fun fatia_de_cada_trecho() {
        assertEquals(0.05, ChapterClock.share(cum, 0), 1e-9)
        assertEquals(0.45, ChapterClock.share(cum, 1), 1e-9)
        assertEquals(0.5, ChapterClock.share(cum, 2), 1e-9)
    }

    @Test fun capitulo_vazio_nao_quebra() {
        val vazio = ChapterClock.cumulative(emptyList())
        assertEquals(0f, ChapterClock.fraction(vazio, 0, 0.5f), 0f)
        assertEquals(0, ChapterClock.sentenceAt(vazio, 0.7f))
        assertEquals(0.0, ChapterClock.share(vazio, 0), 0.0)
    }
}
