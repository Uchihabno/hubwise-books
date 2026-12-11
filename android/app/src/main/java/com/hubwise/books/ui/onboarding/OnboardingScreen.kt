package com.hubwise.books.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.hubwise.books.data.MAX_NAME
import com.hubwise.books.data.cleanName
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlinx.coroutines.launch

private data class Slide(val title: String, val text: String, val art: @Composable () -> Unit)

private val SLIDES = listOf(
    Slide(
        "Seus livros ganham voz.",
        "Importe livros em PDF, EPUB ou TXT e ouça o conteúdo narrado por voz sintética, no trânsito, na caminhada ou no sofá.",
    ) { ArtVoice() },
    Slide(
        "Uma experiência personalizada.",
        "Escolha a voz que combina com você e ajuste a velocidade da narração, de 0.75x a 2x.",
    ) { ArtPersonalize() },
    Slide(
        "Continue de onde parou.",
        "Seu progresso fica salvo automaticamente. Volte ao livro no capítulo e no trecho exatos em que parou.",
    ) { ArtResume() },
)

/*
 * Tela 02 — apresentação em 3 slides (Onboarding.tsx).
 * Arrastar para os lados, Avançar/Voltar, pontos, Pular e Começar agora.
 * Aparece só na primeira vez: onFinish grava a marca no DataStore.
 */
@Composable
fun OnboardingScreen(onFinish: (name: String) -> Unit) {
    // MEL-06: depois dos slides (ou do "Pular"), pergunta como a pessoa quer ser chamada
    var askName by rememberSaveable { mutableStateOf(false) }
    if (askName) {
        // voltar leva de novo aos slides (não fecha o app sem terminar a apresentação)
        androidx.activity.compose.BackHandler { askName = false }
        NameStep(onDone = onFinish)
        return
    }
    OnboardingSlides(onFinish = { askName = true })
}

@Composable
private fun OnboardingSlides(onFinish: () -> Unit) {
    val c = HubWiseTheme.colors
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val index = pager.currentPage
    val isLast = index == SLIDES.lastIndex
    // ao chegar no último slide o "Avançar" some: o foco (TalkBack/teclado) vai para "Começar agora"
    val startFocus = remember { FocusRequester() }
    LaunchedEffect(isLast) {
        if (isLast) runCatching { startFocus.requestFocus() }
    }
    fun go(i: Int) {
        if (i in SLIDES.indices) scope.launch { pager.animateScrollToPage(i) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1} de ${SLIDES.size}", style = MaterialTheme.typography.labelSmall, color = c.text3)
            Spacer(Modifier.weight(1f))
            if (!isLast) {
                TextButton(onClick = onFinish) { Text("Pular", style = MaterialTheme.typography.labelMedium, color = c.text2) }
            }
        }

        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            val slide = SLIDES[page]
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) { slide.art() }
                Spacer(Modifier.height(24.dp))
                if (page == SLIDES.lastIndex) {
                    Text("Seus livros, no seu ritmo.", style = MaterialTheme.typography.labelMedium, color = c.accent)
                    Spacer(Modifier.height(8.dp))
                }
                Text(slide.title, style = MaterialTheme.typography.displaySmall, color = c.text)
                Spacer(Modifier.height(12.dp))
                Text(slide.text, style = MaterialTheme.typography.bodyLarge, color = c.text2)
            }
        }

        // pontos de progresso: cada um leva ao slide
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            SLIDES.forEachIndexed { i, s ->
                val active = i == index
                Box(
                    Modifier
                        .size(48.dp) // área de toque mínima recomendada (48 dp)
                        .clickable { go(i) }
                        .semantics {
                            role = Role.Tab
                            selected = active
                            contentDescription = "Slide ${i + 1}: ${s.title}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(width = if (active) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(if (active) c.primary else c.surface3),
                    )
                }
            }
        }

        if (isLast) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = { go(index - 1) },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.surface2, contentColor = c.text),
                ) { Icon(AppIcons.ArrowLeft, contentDescription = "Voltar") }
                Spacer(Modifier.width(12.dp))
                PrimaryButton("Começar agora", onFinish, Modifier.weight(1f).focusRequester(startFocus))
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // no 1º slide o "Voltar" fica invisível, mas ocupa o lugar (o "Avançar" não muda de posição)
                TextButton(
                    onClick = { go(index - 1) },
                    enabled = index > 0,
                    modifier = if (index == 0) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier,
                ) {
                    Icon(AppIcons.ArrowLeft, contentDescription = null, tint = c.text2, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Voltar", style = MaterialTheme.typography.labelLarge, color = c.text2)
                }
                Spacer(Modifier.weight(1f))
                PrimaryButton("Avançar", { go(index + 1) }, trailing = true)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** MEL-06 · "Como podemos te chamar?" — opcional; o nome fica só no celular */
@Composable
private fun NameStep(onDone: (String) -> Unit) {
    val c = HubWiseTheme.colors
    var name by rememberSaveable { mutableStateOf("") }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.text3,
        focusedLabelColor = c.accent,
        unfocusedLabelColor = c.text2,
        cursorColor = c.primary,
    )
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onDone("") }) { Text("Agora não", style = MaterialTheme.typography.labelMedium, color = c.text2) }
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            Text(
                "Como podemos te chamar?",
                style = MaterialTheme.typography.displaySmall,
                color = c.text,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Seu nome aparece só na saudação do app e fica guardado apenas neste celular. Dá para mudar depois no Perfil.",
                style = MaterialTheme.typography.bodyLarge,
                color = c.text2,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME) },
                label = { Text("Seu nome") },
                placeholder = { Text("Ex.: Ana") },
                singleLine = true,
                colors = colors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone(cleanName(name)) }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PrimaryButton(
            if (cleanName(name).isEmpty()) "Continuar sem nome" else "Continuar",
            { onDone(cleanName(name)) },
            Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: Boolean = false) {
    val c = HubWiseTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = c.primaryFill, contentColor = c.onPrimary),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (trailing) {
            Spacer(Modifier.width(8.dp))
            Icon(AppIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}
