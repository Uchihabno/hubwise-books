package com.hubwise.books.ui.narration

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.SPEEDS
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.Voices
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.formatSpeed
import com.hubwise.books.domain.stepSpeed
import com.hubwise.books.domain.totalAtSpeedSec
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Narração (NarrationSetup.tsx): escolher voz e velocidade do livro,
 * ouvindo as prévias. No A4a a escolha é salva; o áudio é gerado no A4b.
 */
@Composable
fun NarrationScreen(vm: AppViewModel, bookId: String, onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val preview = rememberVoicePreview()
    val book = books.orEmpty().firstOrNull { it.id == bookId }
    val p = prefs

    Column(Modifier.fillMaxSize().background(c.bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.ArrowLeft, "Voltar", onBack)
            Text("Narração", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.semantics { heading() })
        }
        if (books == null || p == null) return@Column
        if (book == null) {
            EmptyState(AppIcons.BookX, "Livro não encontrado", "Ele pode ter sido removido da biblioteca.") {
                AppButton("Voltar", onBack, kind = ButtonKind.TONAL, small = true)
            }
            return@Column
        }

        // abre com a escolha guardada no livro (livros novos já nascem com o padrão)
        var voice by rememberSaveable { mutableStateOf(book.voice) }
        var speed by rememberSaveable { mutableStateOf(book.speed) }
        var asDefault by rememberSaveable { mutableStateOf(false) }
        // trava contra toque duplo em "Salvar" (salvaria duas vezes e voltaria duas telas)
        var saved by rememberSaveable { mutableStateOf(false) }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BookCover(book.title, book.author, book.cover, width = 64.dp, showText = false, decorative = true)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(book.title, style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        "${book.author} · ${book.chapters.size} ${if (book.chapters.size == 1) "capítulo" else "capítulos"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.text2,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Voz", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            VoicePicker(selected = voice, playing = preview.playing, onSelect = { voice = it }, onPreview = { preview.toggle(it, speed) })
            Spacer(Modifier.height(8.dp))
            Text("Toque no ▶ para ouvir uma prévia gravada com a própria voz.", style = MaterialTheme.typography.labelSmall, color = c.text2)

            Spacer(Modifier.height(24.dp))
            Text("Velocidade", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            SpeedStepper(speed, onChange = {
                preview.stop() // a prévia em andamento estava na velocidade antiga
                speed = it
            })
            Spacer(Modifier.height(8.dp))
            Text(
                "Duração estimada: ${formatDuration(book.totalAtSpeedSec(speed))} em ${formatSpeed(speed)}",
                style = MaterialTheme.typography.labelSmall,
                color = c.text2,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )

            Spacer(Modifier.height(20.dp))
            ToggleRow(
                "Usar nos próximos livros",
                "Voz ${voice.label} e ${formatSpeed(speed)} viram o padrão das próximas narrações.",
                asDefault,
            ) { asDefault = it }

            Spacer(Modifier.height(20.dp))
            Text(
                if (vm.canNarrate(book)) "A voz é gerada no seu celular, sem internet. Se o livro estiver tocando, a nova velocidade vale na hora."
                else "Este livro não tem texto para ler. Importe um PDF, EPUB ou TXT para ouvir com a voz do app.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(14.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
        // botão fixo no rodapé, sempre visível (T57)
        Box(Modifier.fillMaxWidth().background(c.bg).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            AppButton(
                "Salvar escolha",
                {
                    if (!saved) {
                        saved = true
                        preview.stop()
                        vm.saveNarration(book.id, voice, speed, asDefault)
                        onBack()
                    }
                },
                Modifier.fillMaxWidth(),
                icon = AppIcons.Check,
            )
        }
    }
}

/** Escolha única entre as vozes, com o botão de prévia de cada uma. */
@Composable
fun VoicePicker(selected: VoiceId, playing: VoiceId?, onSelect: (VoiceId) -> Unit, onPreview: (VoiceId) -> Unit) {
    val c = HubWiseTheme.colors
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Voices.all.forEach { v ->
            val isSel = v.id == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) c.primarySoft else c.surface)
                    .border(1.5.dp, if (isSel) c.primary else c.surface, RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .selectable(selected = isSel, enabled = v.installed, role = Role.RadioButton) { onSelect(v.id) }
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (isSel) c.primaryFill else c.surface2), contentAlignment = Alignment.Center) {
                        // um ícone por voz, como no protótipo (VoiceCard.tsx)
                        val icon = when (v.id) {
                            VoiceId.SANTA -> AppIcons.Sparkles
                            VoiceId.FABER -> AppIcons.AudioLines
                        }
                        Icon(icon, contentDescription = null, tint = if (isSel) c.onPrimary else c.text2, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(v.id.label, style = MaterialTheme.typography.labelLarge, color = if (v.installed) c.text else c.text2)
                        Text(v.description, style = MaterialTheme.typography.labelSmall, color = c.text2)
                        if (!v.installed) {
                            // A4b · D2: a voz premium aparece, com amostra, mas ainda não pode ser escolhida
                            Text("Premium · em breve", style = MaterialTheme.typography.labelSmall, color = c.accent)
                        }
                    }
                }
                val isPlaying = playing == v.id
                IconAction(
                    if (isPlaying) AppIcons.Stop else AppIcons.Play,
                    if (isPlaying) "Parar prévia: ${v.id.label}" else "Ouvir prévia: ${v.id.label}",
                    { onPreview(v.id) },
                    tint = c.accent,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
    }
}

/**
 * − 1.25x + (SpeedStepper do protótipo). Nos limites, o botão fica
 * desativado (o TalkBack lê "desativado"). O valor é anunciado pela linha
 * de duração da tela (um anúncio por toque, não dois).
 */
@Composable
fun SpeedStepper(speed: Float, label: String = "velocidade", onChange: (Float) -> Unit) {
    val c = HubWiseTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(AppIcons.Minus, "Diminuir $label", { onChange(stepSpeed(speed, -1)) }, enabled = speed > SPEEDS.first())
        Text(
            formatSpeed(speed),
            style = MaterialTheme.typography.titleMedium,
            color = c.text,
            modifier = Modifier.weight(1f).semantics { contentDescription = "${label.replaceFirstChar { it.uppercase() }}: ${formatSpeed(speed)}" },
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconAction(AppIcons.Plus, "Aumentar $label", { onChange(stepSpeed(speed, +1)) }, enabled = speed < SPEEDS.last())
    }
}

/** Linha com título, descrição e chave (a linha inteira é a chave). */
@Composable
fun ToggleRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = HubWiseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = c.text)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.primaryFill,
                checkedThumbColor = c.onPrimary,
                uncheckedTrackColor = c.surface3,
                uncheckedThumbColor = c.text2,
                uncheckedBorderColor = c.text3,
            ),
        )
    }
}
