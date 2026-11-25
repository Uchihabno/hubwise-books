package com.hubwise.books.narration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentencesTest {
    @Test fun divide_em_frases_e_junta_as_curtas() {
        val parts = Sentences.split("Capítulo um.\n\nEra uma vez uma biblioteca na Rua das Flores. Ela abria cedo! E fechava tarde?")
        assertEquals(listOf("Capítulo um. Era uma vez uma biblioteca na Rua das Flores.", "Ela abria cedo! E fechava tarde?"), parts)
    }

    @Test fun frase_longa_e_quebrada_sem_perder_texto() {
        val longa = (1..60).joinToString(", ") { "palavra$it" } + "."
        val parts = Sentences.split(longa)
        assertTrue(parts.size > 1)
        assertTrue(parts.all { it.length <= 280 })
        assertEquals(longa.replace(" ", ""), parts.joinToString("").replace(" ", ""))
    }

    @Test fun ignora_trechos_sem_letras() {
        assertEquals(listOf("Fim do livro, obrigado por ouvir até aqui."), Sentences.split("* * *\n\nFim do livro, obrigado por ouvir até aqui."))
    }
}
