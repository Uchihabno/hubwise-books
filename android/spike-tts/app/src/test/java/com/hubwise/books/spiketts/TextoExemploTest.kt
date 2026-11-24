package com.hubwise.books.spiketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextoExemploTest {

    @Test
    fun tamanhoEntre550e650() {
        val n = TextoExemplo.PARAGRAFO.length
        assertTrue("tamanho $n", n in 550..650)
        assertEquals(586, n)
    }

    @Test
    fun contemAsDuasEntradasDoDicionario() {
        assertTrue(TextoExemplo.PARAGRAFO.contains("HubWise Books"))
        assertTrue(Regex("HubWise(?! Books)").containsMatchIn(TextoExemplo.PARAGRAFO))
    }
}
