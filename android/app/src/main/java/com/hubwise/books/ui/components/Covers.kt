package com.hubwise.books.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.hubwise.books.importer.TextStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * UX 2.0 · capas reais dos livros (EPUB: a capa do arquivo; PDF: a 1ª página;
 * ou uma imagem escolhida pelo usuário). Ficam em books/<id>/cover.jpg.
 * As telas carregam fora da thread principal e guardam em memória (até ~24 MB).
 */
object Covers {
    @Volatile var store: TextStore? = null

    private val _version = MutableStateFlow(0)
    /** muda quando alguma capa muda: as telas recarregam */
    val version: StateFlow<Int> = _version

    fun changed() {
        cache.evictAll()
        _version.value++
    }

    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    private fun key(bookId: String, widthPx: Int) = "$bookId@${_version.value}@${widthPx / 64}"

    /** já carregada? (sem tocar no disco: a tela começa com ela e não pisca) */
    fun cached(bookId: String, widthPx: Int): ImageBitmap? = cache.get(key(bookId, widthPx))

    /** carrega reduzida para a largura pedida (px). Chamar fora da thread principal. */
    fun load(bookId: String, widthPx: Int): ImageBitmap? {
        val key = key(bookId, widthPx)
        // o arquivo manda: livro removido (ou capa apagada) não reaparece pelo cache
        val f = store?.coverFile(bookId)?.takeIf { it.isFile } ?: return null
        cache.get(key)?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= widthPx.coerceAtLeast(48)) sample *= 2
        val bmp = BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return bmp.asImageBitmap().also { cache.put(key, it) }
    }

}
