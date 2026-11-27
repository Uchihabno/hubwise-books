package com.hubwise.books.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hubwise.books.R

/*
 * Tema do app = tokens do protótipo (src/styles/tokens.css) em Kotlin.
 * Mesmos nomes e valores, então o que foi validado no protótipo
 * (inclusive o contraste AA) vale aqui também.
 */

@Immutable
data class HubWiseColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val primary: Color,
    /** fundo de botões com texto branco (contraste AA) */
    val primaryFill: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val accent: Color,
    val blue: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val success: Color,
    val error: Color,
    /** fundo de botões de perigo com texto branco (T21) */
    val errorFill: Color,
    val warning: Color,
    val isDark: Boolean,
)

val DarkColors = HubWiseColors(
    bg = Color(0xFF101522),
    surface = Color(0xFF1A2232),
    surface2 = Color(0xFF252F42),
    surface3 = Color(0xFF303B52),
    border = Color(0x24A5ADBD), // 14%
    primary = Color(0xFF7778F5),
    primaryFill = Color(0xFF5F60E8),
    primarySoft = Color(0x297778F5), // 16%
    onPrimary = Color.White,
    accent = Color(0xFFA5A5FF),
    blue = Color(0xFF4F6BFF),
    text = Color.White,
    text2 = Color(0xFFA5ADBD),
    text3 = Color(0xFF8F98AB),
    success = Color(0xFF36C98F),
    error = Color(0xFFEF6262),
    errorFill = Color(0xFFC93C3C),
    warning = Color(0xFFF2B95C),
    isDark = true,
)

val LightColors = HubWiseColors(
    bg = Color(0xFFF4F5FA),
    surface = Color.White,
    surface2 = Color(0xFFECEEF6),
    surface3 = Color(0xFFE0E3EE),
    border = Color(0x17101522), // 9%
    primary = Color(0xFF5B5CE6),
    primaryFill = Color(0xFF5B5CE6),
    primarySoft = Color(0x1F5B5CE6), // 12%
    onPrimary = Color.White,
    accent = Color(0xFF4B4FD6),
    blue = Color(0xFF3F5AE8),
    text = Color(0xFF101522),
    text2 = Color(0xFF4A5263),
    text3 = Color(0xFF5A6275),
    success = Color(0xFF1F9E6C),
    error = Color(0xFFC23A3A),
    errorFill = Color(0xFFC73A3A),
    warning = Color(0xFF8F5C0F),
    isDark = false,
)

val LocalHubWiseColors = staticCompositionLocalOf { DarkColors }

/** Atalho: HubWiseTheme.colors.primary etc. */
object HubWiseTheme {
    val colors: HubWiseColors
        @Composable get() = LocalHubWiseColors.current
}

val Montserrat = FontFamily(
    Font(R.font.montserrat_400, FontWeight.Normal),
    Font(R.font.montserrat_500, FontWeight.Medium),
    Font(R.font.montserrat_600, FontWeight.SemiBold),
    Font(R.font.montserrat_700, FontWeight.Bold),
)

/** UX 2.0 · D3: fonte serifada para ler o texto do livro (Literata, SIL OFL) */
val Literata = FontFamily(
    Font(R.font.literata_400, FontWeight.Normal),
    Font(R.font.literata_600, FontWeight.SemiBold),
)

/** Escala do protótipo: display 28, title 22, headline 18, body 15, label 13, caption 12. */
private val AppTypography = Typography().let { base ->
    // começa com TODOS os estilos do Material em Montserrat; depois ajusta a escala do protótipo
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Montserrat),
        displayMedium = base.displayMedium.copy(fontFamily = Montserrat),
        headlineLarge = base.headlineLarge.copy(fontFamily = Montserrat),
        headlineMedium = base.headlineMedium.copy(fontFamily = Montserrat),
        headlineSmall = base.headlineSmall.copy(fontFamily = Montserrat),
        titleSmall = base.titleSmall.copy(fontFamily = Montserrat),
        bodySmall = base.bodySmall.copy(fontFamily = Montserrat),
    )
}.copy(
    displaySmall = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HubWiseBooksTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    // Os componentes prontos do Material 3 (chaves, barra inferior) leem este esquema.
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.primaryFill, onPrimary = c.onPrimary, primaryContainer = c.primarySoft, onPrimaryContainer = c.text,
            secondary = c.accent, background = c.bg, onBackground = c.text, surface = c.surface, onSurface = c.text,
            surfaceVariant = c.surface2, onSurfaceVariant = c.text2, surfaceContainer = c.surface,
            outline = c.text3, outlineVariant = c.border, error = c.error,
        )
    } else {
        lightColorScheme(
            primary = c.primaryFill, onPrimary = c.onPrimary, primaryContainer = c.primarySoft, onPrimaryContainer = c.text,
            secondary = c.accent, background = c.bg, onBackground = c.text, surface = c.surface, onSurface = c.text,
            surfaceVariant = c.surface2, onSurfaceVariant = c.text2, surfaceContainer = c.surface,
            outline = c.text3, outlineVariant = c.border, error = c.error,
        )
    }
    CompositionLocalProvider(LocalHubWiseColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
