package com.hubwise.books.spiketts

enum class TipoModelo { PIPER_VITS, KOKORO }

/**
 * Uma voz do seletor. Só dados: nomes de arquivo conferidos no Grupo 1
 * (design.md, seção 3.5).
 *
 * @property pasta subpasta dentro de modelos/, no aparelho.
 * @property arquivoModelo nome do arquivo .onnx dentro da pasta.
 * @property speakerId Piper: 0 (um falante). Kokoro pm_santa: 44.
 * @property lang idioma do Kokoro ("pt-br"). Vazio no Piper.
 */
data class Voice(
    val id: String,
    val rotulo: String,
    val pasta: String,
    val tipo: TipoModelo,
    val arquivoModelo: String,
    val speakerId: Int,
    val lang: String = "",
) {
    /** Arquivos que precisam existir na pasta da voz (Requisito 6.11). */
    val arquivosObrigatorios: List<String>
        get() = buildList {
            add(arquivoModelo)
            add(ARQUIVO_TOKENS)
            if (tipo == TipoModelo.KOKORO) add(ARQUIVO_VOICES)
            addAll(ARQUIVOS_ESPEAK)
        }

    companion object {
        const val ARQUIVO_TOKENS = "tokens.txt"
        const val ARQUIVO_VOICES = "voices.bin"
        const val PASTA_ESPEAK = "espeak-ng-data"

        /** Arquivos que o sherpa-onnx v1.13.8 valida dentro de espeak-ng-data. */
        val ARQUIVOS_ESPEAK: List<String> =
            listOf("phontab", "phonindex", "phondata", "intonations").map { "$PASTA_ESPEAK/$it" }
    }
}

object Vozes {
    const val SID_PM_SANTA = 44

    val todas: List<Voice> = listOf(
        Voice(
            id = "piper-faber",
            rotulo = "Piper faber",
            pasta = "piper-faber",
            tipo = TipoModelo.PIPER_VITS,
            arquivoModelo = "pt_BR-faber-medium.onnx",
            speakerId = 0,
        ),
        Voice(
            id = "piper-cadu",
            rotulo = "Piper cadu",
            pasta = "piper-cadu",
            tipo = TipoModelo.PIPER_VITS,
            arquivoModelo = "pt_BR-cadu-medium.onnx",
            speakerId = 0,
        ),
        Voice(
            id = "kokoro-pm_santa",
            rotulo = "Kokoro pm_santa",
            pasta = "kokoro-multi-lang-v1_0",
            tipo = TipoModelo.KOKORO,
            arquivoModelo = "model.onnx",
            speakerId = SID_PM_SANTA,
            lang = "pt-br",
        ),
        Voice(
            id = "kokoro-pm_santa-int8",
            rotulo = "Kokoro pm_santa (int8)",
            pasta = "kokoro-int8-multi-lang-v1_0",
            tipo = TipoModelo.KOKORO,
            arquivoModelo = "model.int8.onnx",
            speakerId = SID_PM_SANTA,
            lang = "pt-br",
        ),
    )
}
