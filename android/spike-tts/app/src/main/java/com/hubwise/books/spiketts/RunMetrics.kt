package com.hubwise.books.spiketts

import java.util.Locale

/**
 * Métricas de uma geração (Requisito 3). Os tempos ficam em nanossegundos,
 * medidos com System.nanoTime(), e só são convertidos na formatação.
 *
 * @property cargaNs tempo de carga do modelo. Nulo quando o modelo foi reutilizado.
 * @property primeiroAudioNs do toque no botão até o primeiro trecho de áudio. Nulo
 *   quando a geração com callback não estiver disponível.
 * @property memMb PSS após a carga do modelo (MB). Em modelo reutilizado, é o valor
 *   da carga original.
 * @property memPicoMb maior PSS observado durante a geração (MB).
 */
data class RunMetrics(
    val vozId: String,
    val threads: Int,
    val exec: Int,
    val cargaNs: Long?,
    val geracaoNs: Long,
    val numAmostras: Int,
    val taxaAmostragemHz: Int,
    val memMb: Long,
    val memPicoMb: Long,
    val primeiroAudioNs: Long?,
    val chars: Int,
) {
    /** Duração do áudio calculada pelas amostras, e não pela reprodução (Requisito 3.3). */
    val audioSegundos: Double
        get() = if (taxaAmostragemHz > 0) numAmostras.toDouble() / taxaAmostragemHz else 0.0

    val geracaoSegundos: Double get() = geracaoNs / NS_POR_SEGUNDO

    /** RTF = tempo de geração ÷ duração do áudio (Requisito 3.2). */
    val rtf: Double
        get() = if (audioSegundos > 0.0) geracaoSegundos / audioSegundos else Double.NaN

    val cargaMs: Long? get() = cargaNs?.let(::nsParaMs)
    val geracaoMs: Long get() = nsParaMs(geracaoNs)
    val primeiroAudioMs: Long? get() = primeiroAudioNs?.let(::nsParaMs)

    val aquecimento: Boolean get() = exec == EXEC_AQUECIMENTO

    /** Linha estável para o Logcat (Requisito 3.6 e 3.7). Usa sempre ponto decimal. */
    fun linhaLog(): String = String.format(
        Locale.US,
        "voz=%s threads=%d exec=%d carga_ms=%s geracao_ms=%d audio_s=%.2f rtf=%.2f " +
            "mem_mb=%d mem_pico_mb=%d primeiro_audio_ms=%s sr_hz=%d chars=%d",
        vozId,
        threads,
        exec,
        cargaMs?.toString() ?: REUTILIZADO,
        geracaoMs,
        audioSegundos,
        rtf,
        memMb,
        memPicoMb,
        primeiroAudioMs?.toString() ?: NAO_SUPORTADO,
        taxaAmostragemHz,
        chars,
    )

    companion object {
        const val EXEC_AQUECIMENTO = 1
        const val REUTILIZADO = "reutilizado"
        const val NAO_SUPORTADO = "nao_suportado"
        private const val NS_POR_SEGUNDO = 1_000_000_000.0

        fun nsParaMs(ns: Long): Long = (ns + 500_000L) / 1_000_000L

        /** Linha de log para uma geração que falhou. Aspas da mensagem viram apóstrofos. */
        fun linhaErro(vozId: String, threads: Int, mensagem: String): String =
            "voz=$vozId threads=$threads erro=\"${mensagem.replace('"', '\'')}\""
    }
}
