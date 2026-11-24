package com.hubwise.books.spiketts

import java.util.Locale

/**
 * Dicionário de pronúncia aplicado ao texto antes da síntese (Requisito 5).
 *
 * - Fonte única das entradas (Requisito 5.8).
 * - Não diferencia maiúsculas de minúsculas (Requisito 5.3).
 * - A entrada mais longa vem antes da mais curta, numa única passada,
 *   para que "HubWise Books" não seja quebrado por "HubWise" (Requisito 5.2).
 */
object PronunciationDictionary {

    val entradas: Map<String, String> = linkedMapOf(
        "HubWise Books" to "Râb-uáiz búks",
        "HubWise" to "Râb-uáiz",
    )

    private val porChaveMinuscula: Map<String, String> =
        entradas.mapKeys { it.key.lowercase(Locale.ROOT) }

    private val regex: Regex = entradas.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }
        .toRegex(RegexOption.IGNORE_CASE)

    fun aplicar(texto: String): String {
        if (texto.isEmpty()) return texto
        return regex.replace(texto) { encontrado ->
            porChaveMinuscula.getValue(encontrado.value.lowercase(Locale.ROOT))
        }
    }
}
