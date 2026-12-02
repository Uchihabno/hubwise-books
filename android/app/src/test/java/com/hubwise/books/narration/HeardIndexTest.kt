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

/** BUG-03 — voltar sozinho só depois de interrupção curta do sistema, nunca em ligação */
class FocusRulesTest {
    @Test fun notificacao_volta_sozinha() {
        assertEquals(true, FocusRules.mayResume(inCall = false))
        assertEquals(true, FocusRules.shouldResume(pending = true, inCall = false, waitedMs = 3_000))
    }

    @Test fun ligacao_fica_pausado() {
        assertEquals(false, FocusRules.mayResume(inCall = true))
        // a ligação ainda está ativa quando o foco volta
        assertEquals(false, FocusRules.shouldResume(pending = true, inCall = true, waitedMs = 3_000))
    }

    @Test fun pausa_do_usuario_ou_espera_longa_nao_volta() {
        assertEquals(false, FocusRules.shouldResume(pending = false, inCall = false, waitedMs = 1_000))
        assertEquals(false, FocusRules.shouldResume(pending = true, inCall = false, waitedMs = FocusRules.MAX_WAIT_MS + 1))
    }
}

/** BUG-03 — continuando do meio de um trecho (com deslocamento), o primeiro trecho é achado */
class ResumeOffsetTest {
    @Test fun primeiro_trecho_depois_de_continuar_e_encontrado() {
        // retomou no trecho 4 (9000 amostras), 3000 para dentro: headShift = 3000
        val shift = 3000L
        val from = 3000L
        val start = longArrayOf(-1, -1, -1, -1, 0 + shift - from, (9000 - from) + shift, -1)
        // alto-falante novo tocou 100 amostras: posição real no trecho 4 = 3100
        assertEquals(4, Narrator.heardIndex(start, 100 + shift))
        // tocou 6100: passou do fim do trecho 4 (9000) para o 5
        assertEquals(5, Narrator.heardIndex(start, 6100 + shift))
    }
}
