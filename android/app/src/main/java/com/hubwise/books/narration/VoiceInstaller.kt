package com.hubwise.books.narration

import android.content.res.AssetManager
import android.os.StatFs
import java.io.File
import java.io.InputStream

/*
 * A4b · H1 — a voz vem dentro do app.
 *
 * O motor de voz (sherpa-onnx) precisa dos arquivos da voz numa pasta de
 * verdade do celular, e não dentro do APK. Por isso, na primeira vez que o
 * usuário ouve um livro, copiamos a voz do APK para o armazenamento interno
 * do app (cerca de 80 MB, poucos segundos). Um arquivo de marca registra a
 * versão copiada: se a voz do APK mudar numa atualização, a cópia é refeita.
 */

/** De onde vêm os arquivos (o APK no app; uma pasta comum nos testes). */
interface VoiceSource {
    /** nomes dentro de uma pasta ("" = raiz da voz); vazio = é arquivo */
    fun list(path: String): List<String>
    fun open(path: String): InputStream
}

class AssetVoiceSource(private val assets: AssetManager, private val root: String) : VoiceSource {
    override fun list(path: String): List<String> = assets.list(join(root, path))?.toList().orEmpty()
    override fun open(path: String): InputStream = assets.open(join(root, path))
}

class NotEnoughSpaceException(val neededMb: Int) :
    IllegalStateException("Falta espaço no celular para preparar a voz. Libere cerca de $neededMb MB e tente de novo.")

class VoiceInstaller(
    private val source: VoiceSource,
    /** pasta final da voz, ex.: files/vozes/piper-faber */
    val dir: File,
    private val version: String,
    private val sizeMb: Int,
    private val freeBytes: (File) -> Long = { f -> StatFs(f.absolutePath).availableBytes },
) {
    private val marker get() = File(dir, ".versao")

    fun isReady(): Boolean = marker.isFile && marker.readText() == version

    /**
     * Garante a voz no armazenamento interno. [progress] recebe de 0 a 1.
     * Chamar fora da thread principal: a primeira vez copia ~80 MB.
     */
    @Synchronized
    fun ensure(progress: (Float) -> Unit = {}) {
        if (isReady()) return
        val parent = dir.parentFile!!.apply { mkdirs() }
        val needed = sizeMb * 1024L * 1024L * 12 / 10 // 20% de folga
        if (freeBytes(parent) < needed) throw NotEnoughSpaceException((needed / (1024 * 1024)).toInt())

        val files = ArrayList<String>()
        collect("", files)
        check(files.isNotEmpty()) { "A voz não veio no app (pasta vazia)." }

        // copia numa pasta temporária e só troca no fim: uma cópia pela metade nunca é usada
        val tmp = File(parent, dir.name + ".tmp").apply { deleteRecursively(); mkdirs() }
        files.forEachIndexed { i, path ->
            val out = File(tmp, path)
            out.parentFile?.mkdirs()
            source.open(path).use { input -> out.outputStream().use { input.copyTo(it, 256 * 1024) } }
            progress((i + 1f) / files.size)
        }
        File(tmp, ".versao").writeText(version)
        dir.deleteRecursively()
        check(tmp.renameTo(dir)) { "Não foi possível preparar a voz." }
    }

    private fun collect(path: String, out: MutableList<String>) {
        val children = source.list(path)
        if (children.isEmpty()) {
            if (path.isNotEmpty()) out += path
            return
        }
        children.sorted().forEach { collect(join(path, it), out) }
    }
}

private fun join(a: String, b: String) = when {
    a.isEmpty() -> b
    b.isEmpty() -> a
    else -> "$a/$b"
}
