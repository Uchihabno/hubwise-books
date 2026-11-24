package com.hubwise.books.spiketts

import android.content.Context
import java.io.File

/** Resultado da verificação dos arquivos de uma voz (Requisitos 6.10 e 6.11). */
sealed interface VerificacaoModelo {
    data class Pronto(val pasta: File) : VerificacaoModelo
    data class PastaAusente(val caminhoEsperado: String) : VerificacaoModelo
    data class ArquivosFaltando(val pasta: String, val arquivos: List<String>) : VerificacaoModelo

    fun mensagem(voz: Voice): String? = when (this) {
        is Pronto -> null
        is PastaAusente ->
            "O modelo \"${voz.rotulo}\" não está no aparelho. Copie a pasta \"${voz.pasta}\" " +
                "para: $caminhoEsperado"
        is ArquivosFaltando ->
            "O modelo \"${voz.rotulo}\" está incompleto em $pasta. Faltam: ${arquivos.joinToString(", ")}"
    }
}

/**
 * Localiza os modelos em getExternalFilesDir(null)/modelos/<voz>/ (Requisito 6.3).
 * Recebe a pasta pronta para poder ser testado sem Android.
 */
class ModelLocator(val pastaModelos: File) {

    /** Cria a pasta de modelos se ela não existir (Requisito 6.4). */
    fun garantirPasta(): Boolean = pastaModelos.isDirectory || pastaModelos.mkdirs()

    fun pastaDaVoz(voz: Voice): File = File(pastaModelos, voz.pasta)

    fun verificar(voz: Voice): VerificacaoModelo {
        val pasta = pastaDaVoz(voz)
        if (!pasta.isDirectory) return VerificacaoModelo.PastaAusente(pasta.absolutePath)
        val faltam = voz.arquivosObrigatorios.filterNot { File(pasta, it).isFile }
        return if (faltam.isEmpty()) {
            VerificacaoModelo.Pronto(pasta)
        } else {
            VerificacaoModelo.ArquivosFaltando(pasta.absolutePath, faltam)
        }
    }

    companion object {
        const val NOME_PASTA = "modelos"

        /** Devolve nulo se o armazenamento externo do app estiver indisponível. */
        fun doContexto(context: Context): ModelLocator? {
            val base = context.getExternalFilesDir(null) ?: return null
            return ModelLocator(File(base, NOME_PASTA))
        }
    }
}
