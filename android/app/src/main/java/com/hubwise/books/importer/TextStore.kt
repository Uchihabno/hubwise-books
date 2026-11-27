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
    }
}
