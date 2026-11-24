package com.hubwise.books.ui.onboarding

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.hubwise.books.ui.theme.HubWiseColors
import com.hubwise.books.ui.theme.HubWiseTheme
import com.hubwise.books.ui.theme.Montserrat

/*
 * Ilustrações próprias do onboarding (onboardingArt.tsx), desenhadas
 * na mesma caixa de 280 × 240. Usam as cores do tema, então mudam
 * junto com o escuro/claro.
 */

private fun path(d: String) = PathParser().parsePathString(d).toPath()

/** "flutuar" (3 s, vai e volta) e "barras" (1,2 s) como no CSS do protótipo */
@Composable
private fun floatOffset(): Float {
    val t = rememberInfiniteTransition(label = "flutuar")
    return t.animateFloat(0f, -5f, infiniteRepeatable(tween(3000, easing = EaseInOut), RepeatMode.Reverse), label = "y").value
}

@Composable
private fun ArtCanvas(draw: DrawScope.(HubWiseColors, TextMeasurer) -> Unit) {
    val c = HubWiseTheme.colors
    val tm = rememberTextMeasurer()
    // em tela baixa, a ilustração encolhe para o texto continuar visível
    Canvas(Modifier.fillMaxWidth().aspectRatio(280f / 240f, matchHeightConstraintsFirst = true)) {
        scale(size.width / 280f, pivot = Offset.Zero) { draw(c, tm) }
    }
}

private fun DrawScope.chip(tm: TextMeasurer, c: HubWiseColors, label: String, x: Float, y: Float, w: Float, h: Float = 26f, size: Float = 11f) {
    translate(x, y) {
        drawRoundRect(c.surface, size = Size(w, h), cornerRadius = CornerRadius(h / 2))
        drawRoundRect(c.border.copy(alpha = c.border.alpha * 2), size = Size(w, h), cornerRadius = CornerRadius(h / 2), style = Stroke(1f))
        // o texto é medido em pixels de tela; a caixa está escalada, então medimos em "unidades" da caixa
        val layout = tm.measure(label, TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = size.sp, color = c.text))
        val k = this.density
        translate((w - layout.size.width / k) / 2, (h - layout.size.height / k) / 2) {
            scale(1f / k, pivot = Offset.Zero) { drawText(layout) }
        }
    }
}

@Composable
fun ArtVoice() {
    val bars = listOf(26f, 44f, 62f, 80f, 58f, 70f, 48f, 34f, 22f)
    val t = rememberInfiniteTransition(label = "barras")
    val k = bars.indices.map { i ->
        t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(i * 90)), label = "b$i")
    }
    val fy = floatOffset()
    ArtCanvas { c, tm ->
        drawCircle(c.primarySoft, 100f, Offset(140f, 128f))
        bars.forEachIndexed { i, h ->
            val hh = h * k[i].value
            drawRoundRect(c.primary, Offset(86f + i * 12, 132f - hh), Size(7f, hh), CornerRadius(3.5f))
        }
        drawPath(path("M58 148c28-10 56-8 82 6 26-14 54-16 82-6v56c-28-10-56-8-82 6-26-14-54-16-82-6Z"), c.surface2)
        drawLine(c.text2, Offset(140f, 154f), Offset(140f, 210f), 2.2f, StrokeCap.Round)
        drawPath(
            path("M74 166c18-5 36-4 52 3M74 180c18-5 36-4 52 3M154 169c16-7 34-8 52-3M154 183c16-7 34-8 52-3"),
            c.text3.copy(alpha = 0.6f),
            style = Stroke(2.2f, cap = StrokeCap.Round),
        )
        chip(tm, c, "PDF", 26f, 62f + fy, 44f)
        chip(tm, c, "EPUB", 206f, 50f + fy, 54f)
        chip(tm, c, "TXT", 214f, 108f + fy, 44f)
    }
}

@Composable
fun ArtPersonalize() {
    val fy = floatOffset()
    ArtCanvas { c, tm ->
        drawCircle(c.primarySoft, 100f, Offset(140f, 122f))
        drawRoundRect(c.surface2, Offset(48f, 38f), Size(184f, 152f), CornerRadius(20f))
        listOf(62f, 104f, 146f).forEachIndexed { i, y ->
            val sel = i == 1
            if (sel) {
                drawRoundRect(c.primarySoft, Offset(58f, y - 17), Size(164f, 34f), CornerRadius(12f))
                drawRoundRect(c.primary, Offset(58f, y - 17), Size(164f, 34f), CornerRadius(12f), style = Stroke(1.5f))
            }
            drawCircle(if (sel) c.primary else c.surface3, 11f, Offset(78f, y))
            drawRoundRect(if (sel) c.text else c.surface3, Offset(98f, y - 7), Size(if (sel) 70f else 58f, 6f), CornerRadius(3f))
            drawRoundRect(c.surface3, Offset(98f, y + 3), Size(if (sel) 50f else 40f, 5f), CornerRadius(2.5f))
            if (sel) {
                drawPath(path("M198 ${y}l5 5 10-10"), c.accent, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        translate(0f, fy) {
            drawRoundRect(c.primaryFill, Offset(148f, 170f), Size(96f, 40f), CornerRadius(20f))
        }
        chipText(tm, "1.25x", 148f, 170f + fy, 96f, 40f, Color.White, 15f)
        drawRoundRect(c.surface3, Offset(36f, 196f), Size(96f, 4f), CornerRadius(2f))
        drawRoundRect(c.primary, Offset(36f, 196f), Size(58f, 4f), CornerRadius(2f))
        drawCircle(c.text, 7f, Offset(94f, 198f))
    }
}

private fun DrawScope.chipText(tm: TextMeasurer, label: String, x: Float, y: Float, w: Float, h: Float, color: Color, size: Float) {
    val layout = tm.measure(label, TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = size.sp, color = color))
    val k = density
    translate(x + (w - layout.size.width / k) / 2, y + (h - layout.size.height / k) / 2) {
        scale(1f / k, pivot = Offset.Zero) { drawText(layout) }
    }
}

@Composable
fun ArtResume() {
    val fy = floatOffset()
    ArtCanvas { c, tm ->
        val hue = 238
        drawCircle(c.primarySoft, 100f, Offset(140f, 122f))
        drawRoundRect(Color.hsl(hue.toFloat(), 0.36f, 0.30f), Offset(52f, 40f), Size(98f, 146f), CornerRadius(10f))
        drawPath(path("M52 40h10v146H52a10 10 0 0 1-10-10V50a10 10 0 0 1 10-10Z"), Color.hsl(hue.toFloat(), 0.36f, 0.22f))
        val ink = Color.hsl(hue.toFloat(), 0.70f, 0.82f, 0.7f)
        drawRoundRect(ink, Offset(66f, 58f), Size(56f, 5f), CornerRadius(2.5f))
        drawRoundRect(ink, Offset(66f, 70f), Size(40f, 8f), CornerRadius(3f))
        drawCircle(Color.hsl(hue.toFloat(), 0.70f, 0.82f, 0.22f), 22f, Offset(101f, 140f))
        translate(0f, fy) { drawPath(path("M128 40h14v30l-7-6-7 6Z"), c.primary) }
        // anel de progresso (68%)
        val r = 40f
        drawCircle(c.surface3, r, Offset(202f, 114f), style = Stroke(7f))
        rotate(-90f, Offset(202f, 114f)) {
            drawArc(c.primary, 0f, 360f * 0.68f, false, Offset(202f - r, 114f - r), Size(2 * r, 2 * r), style = Stroke(7f, cap = StrokeCap.Round))
        }
        drawPath(path("M195 101v26l21-13Z"), c.text)
        chip(tm, c, "Cap. IV · 2:30", 150f, 174f + fy, 104f, 32f)
    }
}
