package com.hubwise.books.domain

/*
 * A7 · H1 — dicionário de pronúncia.
 * Antes de cada trecho virar voz, as palavras cadastradas são trocadas por
 * "como devem soar" (decisão D1: escrito do jeito que se fala). Vale a palavra
 * inteira, sem diferenciar maiúsculas: "Wax" troca "WAX", mas não "Waxillium".
 * O texto mostrado na tela continua o original.
 */
data class PronunciationRule(val word: String, val sayAs: String)

class Pronouncer(rules: List<PronunciationRule>) {
    private val map: Map<String, String>
    private val regex: Regex?

    init {
        val clean = rules
            .map { PronunciationRule(normalize(it.word), normalize(it.sayAs)) }
            .filter { it.word.isNotEmpty() && it.sayAs.isNotEmpty() }
        map = clean.associate { it.word.lowercase() to it.sayAs }
        // as mais longas primeiro: "Wax Ladrian" ganha de "Wax"
        regex = if (clean.isEmpty()) null else Regex(
            "(?<![\\p{L}\\p{N}])(?:" +
                clean.map { it.word }.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } +
                ")(?![\\p{L}\\p{N}])",
            setOf(RegexOption.IGNORE_CASE),
        )
    }

    fun apply(text: String): String {
        val r = regex ?: return text
        return r.replace(normalize(text)) { m -> map[m.value.lowercase()] ?: m.value }
    }

    companion object {
        val NONE = Pronouncer(emptyList())

        /** mesma forma dos acentos (NFC) e espaços simples: "Wax  Ladrian" = "Wax Ladrian" */
        fun normalize(s: String): String =
            java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFC).replace(Regex("\\s+"), " ").trim()
    }
}
