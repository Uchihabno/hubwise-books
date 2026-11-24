package com.hubwise.books.domain

import com.hubwise.books.R

/*
 * Vozes do HubWise Books (data/voices.ts do protótipo). Escolhidas pelo
 * Bruno em 23/11/2026, ouvindo amostras de vozes neurais abertas que rodam
 * NO APARELHO (sem internet e sem custo por caractere):
 *   Santa → motor Kokoro (Apache 2.0) · Faber e Cadu → motor Piper (dados CC0)
 * A prévia toca uma amostra gravada com o próprio motor (res/raw/voz_*.mp3);
 * no A4b, o mesmo modelo gera o livro no celular, então o som é o mesmo.
 */
data class VoiceInfo(
    val id: VoiceId,
    val description: String,
    val engine: String,
    /** frase da prévia */
    val sample: String,
    val sampleRes: Int,
)

object Voices {
    val all = listOf(
        VoiceInfo(
            VoiceId.SANTA, "Narrador expressivo, para romances e contos.", "Kokoro",
            "Olá! Eu sou o Santa, uma das vozes do HubWise Books. Era uma vez um livro que ganhou voz.", R.raw.voz_santa,
        ),
        VoiceInfo(
            VoiceId.FABER, "Leitura clara e firme, boa para não ficção.", "Piper",
            "Olá! Eu sou o Faber. Comigo, seus livros ganham uma leitura clara e firme, no seu ritmo.", R.raw.voz_faber,
        ),
        VoiceInfo(
            VoiceId.CADU, "Tom próximo e tranquilo, para o dia a dia.", "Piper",
            "Olá! Eu sou o Cadu. Escolha um livro e deixe que eu conto a história pra você.", R.raw.voz_cadu,
        ),
    )

    fun of(id: VoiceId) = all.first { it.id == id }
}

/** Velocidades da narração (types/index.ts: SPEEDS). */
val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** Próxima/anterior velocidade da lista (botões − e +). */
fun stepSpeed(current: Float, delta: Int): Float {
    val i = SPEEDS.indexOfFirst { it == current }.takeIf { it >= 0 } ?: SPEEDS.indexOf(1f)
    return SPEEDS[(i + delta).coerceIn(0, SPEEDS.lastIndex)]
}

/** Duração total na velocidade escolhida (arredonda para cima, como remainingAtSpeedSec). */
fun Book.totalAtSpeedSec(speed: Float): Int = kotlin.math.ceil(totalSec / speed.coerceAtLeast(0.1f)).toInt()
