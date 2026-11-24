package com.hubwise.books.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hubwise.books.ui.components.LogoMark
import com.hubwise.books.ui.components.Wordmark
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Duração da abertura, igual ao protótipo. */
const val SPLASH_MS = 2400L

/*
 * Tela 01 — abertura com logo, nome e slogan (Splash.tsx).
 * Sai sozinha em ~2,4 s; um toque pula a espera.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val c = HubWiseTheme.colors
    val done by rememberUpdatedState(onDone)
    val mark = remember { Animatable(0.7f) }
    val fadeName = remember { Animatable(0f) }
    val fadeSlogan = remember { Animatable(0f) }
    val loader = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { mark.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        launch { delay(250); fadeName.animateTo(1f, tween(600)) }
        launch { delay(450); fadeSlogan.animateTo(1f, tween(600)) }
        launch { loader.animateTo(1f, tween(2200, easing = FastOutSlowInEasing)) }
        delay(SPLASH_MS)
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            // brilho suave atrás da marca, centrado a 42% da altura (como no protótipo)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(c.primary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width / 2, size.height * 0.42f),
                        radius = size.width * 0.72f,
                    ),
                )
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { done() }
            .clearAndSetSemantics {
                contentDescription = "HubWise Books. Toque para continuar"
                role = Role.Button
                onClick { done(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            LogoMark(
                92.dp,
                animated = true,
                modifier = Modifier
                    .scale(mark.value)
                    .alpha(((mark.value - 0.7f) / 0.3f).coerceIn(0f, 1f))
                    .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = c.primary, spotColor = c.primary),
            )
            Spacer(Modifier.height(24.dp))
            Wordmark(28.sp, modifier = Modifier.alpha(fadeName.value))
            Spacer(Modifier.height(16.dp))
            Text(
                "Conhecimento que acompanha você.",
                style = MaterialTheme.typography.bodyLarge,
                color = c.text2,
                modifier = Modifier.alpha(fadeSlogan.value),
            )
            Spacer(Modifier.height(64.dp))
            Canvas(Modifier.size(72.dp, 3.dp).clip(RoundedCornerShape(3.dp))) {
                drawRect(c.surface2)
                drawRect(c.primary, Offset.Zero, Size(size.width * loader.value, size.height))
            }
        }
    }
}

