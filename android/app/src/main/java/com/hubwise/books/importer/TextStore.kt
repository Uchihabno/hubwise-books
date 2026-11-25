package com.hubwise.books.importer

import java.io.File

/*
 * Guarda o texto de cada capítulo em arquivos do próprio app
 * (pasta privada, ninguém mais acessa): books/<id>/<n>.txt.
 * O motor de voz (A4) lê daqui. Remover o livro apaga a pasta.
 */
class TextStore(private val root: File) {
    private fun dir(bookId: String) = File(root, "books/${bookId.replace(Regex("[^A-Za-z0-9._-]"), "_")}")

    fun save(bookId: String, chapters: List<RawChapter>) {
        val d = dir(bookId)
        d.deleteRecursively()
        d.mkdirs()
        chapters.forEachIndexed { i, c -> File(d, "$i.txt").writeText(c.text, Charsets.UTF_8) }
    }

    fun hasChapter(bookId: String, index: Int): Boolean = File(dir(bookId), "$index.txt").isFile

    fun chapterText(bookId: String, index: Int): String? = File(dir(bookId), "$index.txt").takeIf { it.exists() }?.readText(Charsets.UTF_8)

    fun delete(bookId: String) {
        dir(bookId).deleteRecursively()
    }
}
