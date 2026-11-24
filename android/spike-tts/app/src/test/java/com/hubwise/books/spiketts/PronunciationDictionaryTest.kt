package com.hubwise.books.spiketts

import org.junit.Assert.assertEquals
import org.junit.Test

class PronunciationDictionaryTest {

    private fun aplicar(texto: String) = PronunciationDictionary.aplicar(texto)

    @Test
    fun substituiNomeCompleto() {
        assertEquals("Abra o Râb-uáiz búks.", aplicar("Abra o HubWise Books."))
    }

    @Test
    fun substituiNomeCurto() {
        assertEquals("Abra o Râb-uáiz.", aplicar("Abra o HubWise."))
    }

    @Test
    fun nomeCompletoTemPrioridadeSobreOCurto() {
        assertEquals("Râb-uáiz búks e Râb-uáiz", aplicar("HubWise Books e HubWise"))
    }

    @Test
    fun substituiTodasAsOcorrencias() {
        assertEquals("Râb-uáiz, Râb-uáiz, Râb-uáiz", aplicar("HubWise, HubWise, HubWise"))
    }

    @Test
    fun textoSemOcorrenciaNaoMuda() {
        assertEquals("Nada a trocar", aplicar("Nada a trocar"))
    }

    @Test
    fun naoDiferenciaMaiusculasDeMinusculas() {
        assertEquals("Râb-uáiz búks", aplicar("hubwise books"))
        assertEquals("Râb-uáiz", aplicar("HUBWISE"))
        assertEquals("Râb-uáiz", aplicar("hUbWiSe"))
    }

    @Test
    fun textoVazio() {
        assertEquals("", aplicar(""))
    }

    @Test
    fun resultadoNaoEReprocessado() {
        // "Râb-uáiz búks" não contém nenhuma chave do dicionário.
        val uma = aplicar("HubWise Books")
        assertEquals(uma, aplicar(uma))
    }
}
