package com.hubwise.books.importer

import java.io.File

/*
 * Guarda o texto de cada capítulo em arquivos do próprio app
 * (pasta privada, ninguém mais acessa): books/<id>/<n>.txt.
 * O motor de voz (A4) lê daqui. Remover o livro apaga a pasta.
 */
class TextStore(private val root: File) {
    private companion object {
        const val MAX_COVER_PX = 900
    }

    private fun dir(bookId: String) = File(root, "books/${bookId.replace(Regex("[^A-Za-z0-9._-]"), "_")}")

    fun save(bookId: String, chapters: List<RawChapter>) {
        val d = dir(bookId)
        d.deleteRecursively()
        d.mkdirs()
        chapters.forEachIndexed { i, c -> File(d, "$i.txt").writeText(c.text, Charsets.UTF_8) }
    }

    private fun staged(bookId: String) = File(dir(bookId).parentFile, dir(bookId).name + ".novo")

    /**
     * MEL-03: escreve os capítulos novos ao lado dos atuais, sem mexer neles.
     * Só depois de o banco aceitar a divisão nova, [commitStaged] troca as pastas
     * (duas renomeações): texto e capítulos do banco nunca ficam desencontrados por muito tempo.
     */
    fun stage(bookId: String, chapters: List<RawChapter>) {
        val d = staged(bookId)
        d.deleteRecursively()
        d.mkdirs()
        chapters.forEachIndexed { i, c -> File(d, "$i.txt").writeText(c.text, Charsets.UTF_8) }
    }

    /** troca a pasta atual pela preparada em [stage]; a capa atual continua se não veio outra */
    fun commitStaged(bookId: String) {
        val d = dir(bookId)
        val s = staged(bookId)
        if (!s.isDirectory) return
        val cover = File(d, "cover.jpg")
        if (cover.isFile && !File(s, "cover.jpg").exists()) cover.renameTo(File(s, "cover.jpg"))
        val old = File(d.parentFile, d.name + ".velho")
        old.deleteRecursively()
        if (d.exists() && !d.renameTo(old)) d.deleteRecursively()
        if (!s.renameTo(d)) {
            // não deu para renomear (raro): copia e apaga a preparada
            s.copyRecursively(d, overwrite = true)
            s.deleteRecursively()
        }
        old.deleteRecursively()
    }

    /** descarta a pasta preparada (a troca no banco não aconteceu) */
    fun discardStaged(bookId: String) {
        staged(bookId).deleteRecursively()
    }

    fun hasChapter(bookId: String, index: Int): Boolean = File(dir(bookId), "$index.txt").isFile

    fun chapterText(bookId: String, index: Int): String? = File(dir(bookId), "$index.txt").takeIf { it.exists() }?.readText(Charsets.UTF_8)

    // ---- UX 2.0 · capa real do livro (books/<id>/cover.jpg) ----

    fun coverFile(bookId: String): File = File(dir(bookId), "cover.jpg")

    fun hasCover(bookId: String): Boolean = coverFile(bookId).isFile

    /**
     * Guarda a capa reduzida (até 900 px de altura, JPEG): ~100 KB por livro.
     * Devolve false se a imagem não pôde ser lida.
     */
    fun saveCover(bookId: String, image: ByteArray): Boolean = runCatching {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(image, 0, image.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        // reduz já na leitura, pelo lado maior (panorama ou imagem fina não estouram a memória)
        var sample = 1
        while (bounds.outHeight / (sample * 2) >= MAX_COVER_PX || bounds.outWidth / (sample * 2) >= MAX_COVER_PX) sample *= 2
        val bmp = android.graphics.BitmapFactory.decodeByteArray(image, 0, image.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return false
        val scale = minOf(1f, MAX_COVER_PX.toFloat() / bmp.height, MAX_COVER_PX.toFloat() / bmp.width)
        val scaled = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
        } else {
            bmp
        }
        val f = coverFile(bookId)
        f.parentFile?.mkdirs()
        val tmp = File.createTempFile("cover", ".tmp", f.parentFile)
        try {
            tmp.outputStream().use { scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
            tmp.renameTo(f)
        } finally {
            tmp.delete()
        }
    }.getOrDefault(false)

    fun delete(bookId: String) {
        dir(bookId).deleteRecursively()
        staged(bookId).deleteRecursively()
    }
}
