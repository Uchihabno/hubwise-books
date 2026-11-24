package com.hubwise.books.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.hubwise.books.ui.theme.HubWiseTheme
import com.hubwise.books.ui.theme.Montserrat

/*
 * Marca HubWise Books: livro aberto + ondas sonoras saindo dele.
 * Mesmo desenho do Logo.tsx (caixa de 72 × 72). Animado, as ondas
 * "respiram" como no protótipo.
 */

private val bookPath = PathParser().parsePathString("M14 46c7-3 15-3 22 1 7-4 15-4 22-1V26c-7-3-15-3-22 1-7-4-15-4-22-1v20Z").toPath()

@Composable
fun LogoMark(size: Dp = 72.dp, animated: Boolean = false, modifier: Modifier = Modifier) {
    val fill = HubWiseTheme.colors.primaryFill
    val waves: List<State<Float>>? = if (animated) {
        val t = rememberInfiniteTransition(label = "ondas")
        listOf(0, 180, 360).map { delay ->
            t.animateFloat(
                initialValue = 0.45f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    tween(1100, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse,
                    StartOffset(delay),
                ),
                label = "onda",
            )
        }
    } else {
        null
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 72f, pivot = Offset.Zero) {
            drawRoundRect(fill, size = Size(72f, 72f), cornerRadius = CornerRadius(20f))
            val stroke = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(bookPath, Color.White, style = stroke)
            drawLine(Color.White, Offset(36f, 27f), Offset(36f, 47f), 2.6f, StrokeCap.Round)
            // ondas: (x, base, altura)
            listOf(Triple(30f, 19f, 3f), Triple(36f, 20f, 7f), Triple(42f, 19f, 3f)).forEachIndexed { i, (x, base, h) ->
                val k = waves?.get(i)?.value ?: 1f
                drawLine(Color.White, Offset(x, base), Offset(x, base - h * k), 2.6f, StrokeCap.Round)
            }
        }
    }
}

/** "HubWise Books" com "Books" em destaque, como no protótipo. */
@Composable
fun Wordmark(fontSize: TextUnit = 26.sp, modifier: Modifier = Modifier) {
    val c = HubWiseTheme.colors
    val text = remember(c) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.Medium)) { append("HubWise ") }
            withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.Bold)) { append("Books") }
        }
    }
    Text(text, modifier = modifier, fontFamily = Montserrat, fontSize = fontSize, letterSpacing = (-0.01).em)
}
