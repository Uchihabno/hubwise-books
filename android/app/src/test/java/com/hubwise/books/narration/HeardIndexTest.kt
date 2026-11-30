package com.hubwise.books.narration

import org.junit.Assert.assertEquals
import org.junit.Test

/** BUG-01 — o destaque do texto segue o trecho que o alto-falante toca, também ao continuar do meio do capítulo. */
class HeardIndexTest {
    @Test fun leitura_desde_o_comeco() {
        val start = longArrayOf(0, 1000, 2500, -1, -1)
        assertEquals(0, Narrator.heardIndex(start, 0))
        assertEquals(0, Narrator.heardIndex(start, 999))
        assertEquals(1, Narrator.heardIndex(start, 1000))
        // o trecho 2 já está no buffer, mas o alto-falante ainda toca o 1
        assertEquals(1, Narrator.heardIndex(start, 2400))
        assertEquals(2, Narrator.heardIndex(start, 3000))
    }

    @Test fun continuando_do_meio_do_capitulo() {
        // retomou no trecho 3: os anteriores nunca tocaram nesta leitura
        val start = longArrayOf(-1, -1, -1, 0, 1200, -1)
        assertEquals(3, Narrator.heardIndex(start, 500))
        assertEquals(4, Narrator.heardIndex(start, 1300))
    }

    @Test fun nada_tocado_ainda() {
        assertEquals(-1, Narrator.heardIndex(longArrayOf(-1, -1, 500), 100))
        assertEquals(-1, Narrator.heardIndex(longArrayOf(-1, -1, -1), 100))
    }
}
