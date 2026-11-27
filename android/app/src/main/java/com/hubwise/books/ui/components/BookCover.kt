package com.hubwise.books.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hubwise.books.domain.CoverArt
import com.hubwise.books.domain.CoverMotif
import com.hubwise.books.ui.theme.Montserrat

/*
 * Capa ilustrativa gerada por código (Cover.tsx): uma cor e um motivo
 * gráfico por livro. Evita capas de editoras, que têm direitos.
 * No A3, a capa extraída do EPUB/PDF substitui esta quando existir.
 */

private fun hsl(h: Int, s: Float, l: Float, a: Float = 1f) = Color.hsl(h.toFloat(), s, l, a)

/** Desenha o motivo na caixa 100 × 150 do protótipo. */
private fun DrawScope.motif(art: CoverArt) {
    val ink = hsl(art.hue, 0.70f, 0.78f, 0.55f)
    val soft = hsl(art.hue, 0.60f, 0.70f, 0.18f)
    when (art.motif) {
        CoverMotif.ARCS -> {
            listOf(18f, 30f, 42f, 54f, 66f).forEach { r -> drawCircle(ink, r, Offset(100f, 150f), style = Stroke(1.2f)) }
            drawCircle(ink, 10f, Offset(100f, 150f))
        }
        CoverMotif.LINES -> {
            repeat(9) { i -> drawLine(ink, Offset(-10f, 80f + i * 14), Offset(110f, 30f + i * 14), 1.2f) }
            drawRect(soft, Offset(62f, 118f), Size(26f, 26f))
            drawRect(ink, Offset(62f, 118f), Size(26f, 26f), style = Stroke(1.2f))
        }
        CoverMotif.SUN -> {
            drawCircle(soft, 34f, Offset(50f, 104f))
            drawCircle(ink, 20f, Offset(50f, 104f))
            val hill = Path().apply {
                moveTo(0f, 132f)
                quadraticTo(25f, 120f, 50f, 132f)
                quadraticTo(75f, 144f, 100f, 132f)
                lineTo(100f, 150f)
                lineTo(0f, 150f)
                close()
            }
            drawPath(hill, soft)
        }
        CoverMotif.WAVES -> {
            listOf(96f, 108f, 120f, 132f).forEachIndexed { i, y ->
                val p = Path().apply {
                    moveTo(-5f, y)
                    quadraticTo(20f, y - 10 - i * 2, 45f, y)
                    quadraticTo(70f, y + 10 + i * 2, 95f, y)
                    quadraticTo(120f, y - 10 - i * 2, 145f, y)
                }
                drawPath(p, ink, style = Stroke(1.3f, cap = StrokeCap.Round))
            }
        }
    }
}

/**
 * @param width largura; a altura segue a proporção 2:3
 * @param showText capas pequenas escondem o texto (o título aparece fora)
 * @param decorative capa dentro de algo que já diz o título: o TalkBack ignora
 */
@Composable
fun BookCover(
    title: String,
    author: String,
    art: CoverArt,
    width: Dp = 120.dp,
    showText: Boolean = true,
    decorative: Boolean = false,
    modifier: Modifier = Modifier,
    /** UX 2.0: com o id, mostra a capa real do livro quando houver */
    bookId: String? = null,
) {
    if (bookId != null) {
        val version by Covers.version.collectAsState()
        val px = with(LocalDensity.current) { width.roundToPx() }
        // começa com a imagem já carregada (sem piscar); lê do disco fora da thread principal
        var real by remember(bookId, version, px) { mutableStateOf(Covers.cached(bookId, px)) }
        LaunchedEffect(bookId, version, px) {
            real = withContext(Dispatchers.IO) { Covers.load(bookId, px) }
        }
        val img = real
        if (img != null) {
            val shape = RoundedCornerShape(if (width < 70.dp) 6.dp else 10.dp)
            Image(
                img,
                contentDescription = if (decorative) null else "Capa de $title, de $author",
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .then(if (decorative) Modifier.clearAndSetSemantics { } else Modifier)
                    .size(width, width * 1.5f)
                    .shadow(8.dp, shape)
                    .clip(shape),
            )
            return
        }
    }
    val shape = RoundedCornerShape(if (width < 70.dp) 6.dp else 10.dp)
    val a11y = if (decorative) {
        Modifier.clearAndSetSemantics { }
    } else {
        Modifier.clearAndSetSemantics { contentDescription = "Capa de $title, de $author" }
    }
    Box(
        modifier
            .then(a11y)
            .size(width, width * 1.5f)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(hsl(art.hue, 0.36f, 0.24f)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 100f, pivot = Offset.Zero) { motif(art) }
        }
        if (showText) {
            val big = width >= 110.dp
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.62f)
                    .padding(horizontal = width * if (big) 0.10f else 0.09f, vertical = width * if (big) 0.12f else 0.09f),
            ) {
                Text(
                    author,
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = Montserrat,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (maxOf(7f, width.value * 0.062f)).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(width * 0.04f))
                Text(
                    title,
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = (maxOf(10f, width.value * 0.115f)).sp,
                    lineHeight = (maxOf(10f, width.value * 0.115f) * 1.08f).sp,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // lombada: faixa sutil que dá aspecto de livro físico
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(width * 0.07f)
                .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f), Color.Transparent))),
        )
    }
}
