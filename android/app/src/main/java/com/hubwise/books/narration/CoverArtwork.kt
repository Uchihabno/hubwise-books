package com.hubwise.books.narration

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.ColorUtils
import com.hubwise.books.domain.Book
import java.io.ByteArrayOutputStream

/*
 * A5 · H1.2 — capa para a notificação e a tela de bloqueio.
 * A capa do app é desenhada pelo Compose; aqui fazemos uma versão simples
 * (mesma cor do livro, arcos e título) num PNG, guardado por livro.
 */
object CoverArtwork {
    private var cache: Pair<String, ByteArray>? = null

    @Synchronized
    fun png(book: Book): ByteArray {
        val key = "${book.id}|${book.title}|${book.cover.hue}"
        cache?.takeIf { it.first == key }?.let { return it.second }
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(ColorUtils.HSLToColor(floatArrayOf(book.cover.hue.toFloat(), 0.36f, 0.24f)))
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(floatArrayOf(book.cover.hue.toFloat(), 0.70f, 0.78f)), 140)
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        listOf(90f, 150f, 210f, 270f, 330f).forEach { r -> c.drawCircle(size.toFloat(), size.toFloat(), r, ink) }
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val layout = StaticLayout.Builder.obtain(book.title, 0, book.title.length, text, size - 96)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(5)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        c.save()
        c.translate(48f, 56f)
        layout.draw(c)
        c.restore()
        val bytes = ByteArrayOutputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        bmp.recycle()
        cache = key to bytes
        return bytes
    }
}
