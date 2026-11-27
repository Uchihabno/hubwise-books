package com.hubwise.books.ui.narration

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hubwise.books.domain.SPEEDS
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.domain.Voices
import com.hubwise.books.domain.formatSpeed
import com.hubwise.books.domain.stepSpeed
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Controles de narração usados no Player e no Perfil (UX 2.0: a tela
 * Narração saiu; voz e velocidade do livro ficam nos atalhos do Player,
 * e o padrão dos próximos livros fica no Perfil).
 */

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
