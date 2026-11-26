package com.hubwise.books.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hubwise.books.domain.ListeningStats
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.theme.HubWiseTheme
import java.time.format.TextStyle
import java.util.Locale

/** "0 min", "45 min", "3h 05min" */
fun formatListened(sec: Int): String {
    val m = sec / 60
    return if (m < 60) "$m min" else "%dh %02dmin".format(m / 60, m % 60)
}

private val ptBR = Locale.forLanguageTag("pt-BR")

/** A7 · H2 — o seu tempo ouvindo (só áudio que tocou de verdade). */
@Composable
fun StatsSection(s: ListeningStats) {
    val c = HubWiseTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Hoje", formatListened(s.todaySec))
            Stat("7 dias", formatListened(s.weekSec))
            Stat("Total", formatListened(s.totalSec))
        }
        Spacer(Modifier.height(16.dp))
        // gráfico dos últimos 7 dias (o TalkBack lê a lista de dias e tempos)
        val max = (s.last7.maxOfOrNull { it.second } ?: 0).coerceAtLeast(60)
        val summary = s.last7.mapIndexed { i, (d, sec) ->
            val name = if (i == s.last7.lastIndex) "hoje" else d.dayOfWeek.getDisplayName(TextStyle.FULL, ptBR)
            "$name: ${formatListened(sec)}"
        }.joinToString("; ")
        Row(
            Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { contentDescription = "Últimos 7 dias. $summary" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            s.last7.forEachIndexed { i, (d, sec) ->
                val today = i == s.last7.lastIndex
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    val frac = (sec.toFloat() / max).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height((4 + 68 * frac).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (today) c.primaryFill else if (sec > 0) c.primary.copy(alpha = 0.55f) else c.surface3),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        d.dayOfWeek.getDisplayName(TextStyle.SHORT, ptBR).take(3).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (today) c.accent else c.text3,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Sequência", if (s.streakDays == 1) "1 dia" else "${s.streakDays} dias")
            Stat("Concluídos", "${s.booksCompleted}")
            Stat("Ouvindo", "${s.booksInProgress}")
            Stat("Na biblioteca", "${s.booksTotal}")
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    val c = HubWiseTheme.colors
    Column(
        // o TalkBack lê "Hoje: 45 min" (rótulo antes do valor)
        Modifier.clearAndSetSemantics { contentDescription = "$label: $value" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = c.text, textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.text2)
    }
}

/** linha que abre outra tela do Perfil */
@Composable
fun ProfileLink(title: String, subtitle: String, onClick: () -> Unit) {
    val c = HubWiseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = c.text)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = c.text3)
    }
}
