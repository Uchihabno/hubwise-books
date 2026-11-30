package com.hubwise.books.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hubwise.books.domain.ReadingStatus

/*
 * MEL-01 · cor + ícone + nome para cada status (a cor nunca vai sozinha:
 * daltonismo, TalkBack e tema claro). Fundo na cor do status e ícone em
 * azul-marinho: contraste acima de 3,8:1 nos quatro, nos dois temas.
 */
object StatusColors {
    val reading = Color(0xFF4F6BFF) // azul da marca
    val queued = Color(0xFF7778F5) // roxo da marca
    val want = Color(0xFFF2B544) // âmbar
    val read = Color(0xFF3DBE8B) // verde
    val ink = Color(0xFF101522) // navy

    fun of(s: ReadingStatus): Color? = when (s) {
        ReadingStatus.READING -> reading
        ReadingStatus.QUEUED -> queued
        ReadingStatus.WANT -> want
        ReadingStatus.READ -> read
        ReadingStatus.NONE -> null
    }

    fun icon(s: ReadingStatus): ImageVector? = when (s) {
        ReadingStatus.READING -> AppIcons.Headphones
        ReadingStatus.QUEUED -> AppIcons.ListOrdered
        ReadingStatus.WANT -> AppIcons.Bookmark
        ReadingStatus.READ -> AppIcons.Check
        ReadingStatus.NONE -> null
    }
}

/**
 * Etiqueta do status. Na capa: só o ícone (e a posição, se na fila: "2º");
 * com [showLabel], o nome também (Detalhes, lista). Decorativa: quem lê o
 * status para o TalkBack é o cartão do livro.
 */
@Composable
fun StatusBadge(status: ReadingStatus, modifier: Modifier = Modifier, queuePos: Int? = null, showLabel: Boolean = false) {
    val color = StatusColors.of(status) ?: return
    val icon = StatusColors.icon(status) ?: return
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = StatusColors.ink, modifier = Modifier.size(14.dp))
        val text = when {
            showLabel && queuePos != null -> "${status.label} · ${queuePos}º"
            showLabel -> status.label
            queuePos != null -> "${queuePos}º"
            else -> null
        }
        if (text != null) {
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = StatusColors.ink)
        }
    }
}

/** "Lendo" / "Na fila, 2º" — para o TalkBack */
fun statusSpoken(status: ReadingStatus, queuePos: Int?): String? = when (status) {
    ReadingStatus.NONE -> null
    ReadingStatus.QUEUED -> if (queuePos != null) "Na fila, ${queuePos}º" else "Na fila"
    else -> status.label
}
