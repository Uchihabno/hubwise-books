package com.hubwise.books.domain

import com.hubwise.books.R

/*
 * Catálogo de vozes do HubWise Books (A4b).
 * Teste das vozes (spike A0, 24/11/2026, POCO X6 Pro):
 *   Faber  → Piper, gera ~5x mais rápido que a fala: vem DENTRO do app.
 *   Santa  → Kokoro int8, mais natural, mas mais lenta que a fala: vira a
 *            "voz premium", que prepara o capítulo antes (depois do A8).
 *   Cadu   → reprovada na escuta pelo PO; saiu do catálogo.
 * Voz nova entra aqui, sem mudar o motor de leitura.
 */
enum class VoiceAvailability { INSTALLED, PREMIUM_SOON }

data class VoiceInfo(
    val id: VoiceId,
    val description: String,
    val engine: String,
    /** frase da prévia */
    val sample: String,
    val sampleRes: Int,
    val availability: VoiceAvailability,
    /** espaço ocupado no celular */
    val sizeMb: Int,
) {
    val installed get() = availability == VoiceAvailability.INSTALLED
}

object Voices {
    val all = listOf(
        VoiceInfo(
            VoiceId.FABER, "Leitura clara e firme, gerada no seu celular, sem internet.", "Piper",
            "Olá! Eu sou o Faber. Comigo, seus livros ganham uma leitura clara e firme, no seu ritmo.", R.raw.voz_faber,
            VoiceAvailability.INSTALLED, 77,
        ),
        VoiceInfo(
            VoiceId.SANTA, "Narrador expressivo e mais natural, para romances e contos.", "Kokoro",
            "Olá! Eu sou o Santa, uma das vozes do HubWise Books. Era uma vez um livro que ganhou voz.", R.raw.voz_santa,
            VoiceAvailability.PREMIUM_SOON, 181,
        ),
    )

    /** voz usada quando nada foi escolhido (ou quando a escolhida não está instalada) */
    val DEFAULT = VoiceId.FABER

    fun of(id: VoiceId) = all.first { it.id == id }

    fun isInstalled(id: VoiceId) = of(id).installed

    /** troca uma voz que não está no celular pela padrão */
    fun usable(id: VoiceId?): VoiceId = id?.takeIf { isInstalled(it) } ?: DEFAULT
}

/** Velocidades da narração (types/index.ts: SPEEDS). */
val SPEEDS = listOf(0.75f, 0.8f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)

/** beta6 · quanto os botões de voltar e avançar pulam, em segundos (feedback: 15/30 s perdia cenas) */
val SKIP_OPTIONS = listOf(5, 10, 15, 30)
const val DEFAULT_SKIP = 10

/** Próxima/anterior velocidade da lista (botões − e +). */
fun stepSpeed(current: Float, delta: Int): Float {
    val i = SPEEDS.indexOfFirst { it == current }.takeIf { it >= 0 } ?: SPEEDS.indexOf(1f)
    return SPEEDS[(i + delta).coerceIn(0, SPEEDS.lastIndex)]
}

/** Duração total na velocidade escolhida (arredonda para cima, como remainingAtSpeedSec). */
fun Book.totalAtSpeedSec(speed: Float): Int = kotlin.math.ceil(totalSec / speed.coerceAtLeast(0.1f)).toInt()
