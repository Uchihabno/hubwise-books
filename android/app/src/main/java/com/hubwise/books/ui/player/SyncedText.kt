package com.hubwise.books.ui.player

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * A6 · texto sincronizado (protótipo: SyncedText em Player.tsx).
 * Mostra os trechos do capítulo exatamente como a voz lê (decisão D1),
 * com o atual em destaque, os lidos apagados, rolagem que acompanha a voz
 * e toque num trecho para ir até ele.
 */

/** A−, A, A+ (decisão D3) */
private val SIZES = listOf(15, 17, 20)

@Composable
fun SyncedText(
    vm: AppViewModel,
    bookId: String,
    chapter: Int,
    /** trecho atual (a partir de 0); -1 = nenhum */
    current: Int,
    textSize: Int,
    /** sem trecho salvo: posição estimada no capítulo (0 a 1) */
    estimate: Float? = null,
    onTap: (Int) -> Unit,
) {
    val c = HubWiseTheme.colors
    // o texto vem do arquivo: lido fora da thread principal
    var parts by remember(bookId, chapter) { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(bookId, chapter) {
        parts = withContext(Dispatchers.IO) { vm.chapterParts(bookId, chapter) }
    }
    val list = rememberLazyListState()
    val current = if (current < 0 && estimate != null && !parts.isNullOrEmpty()) {
        (estimate * parts!!.size).toInt().coerceIn(0, parts!!.lastIndex)
    } else {
        current
    }
    var follow by remember(bookId, chapter) { mutableStateOf(true) }
    val context = LocalContext.current
    val noMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val gap = with(LocalDensity.current) { 48.dp.toPx() }

    // o dedo rolou o texto: a rolagem automática para (H3.2)
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect { if (it is DragInteraction.Start) follow = false }
    }
    // acompanha a voz: o trecho atual fica visível, com um pouco de contexto acima
    LaunchedEffect(current, follow, parts) {
        if (!follow || current < 0 || parts.isNullOrEmpty()) return@LaunchedEffect
        val target = current.coerceAtMost(parts!!.lastIndex)
        if (noMotion) {
            list.scrollToItem(target, -gap.toInt())
        } else {
            list.animateScrollToItem(target)
            list.animateScrollBy(-gap)
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(380.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .semantics { contentDescription = "Texto do capítulo" },
        ) {
            val p = parts
            when {
                p == null -> Unit
                p.isEmpty() -> Text(
                    "Este capítulo não tem texto para mostrar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text2,
                    modifier = Modifier.padding(20.dp),
                )
                else -> LazyColumn(
                    state = list,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.selectableGroup(),
                ) {
                    itemsIndexed(p) { i, s ->
                        val isCurrent = i == current
                        val read = current >= 0 && i < current
                        Text(
                            s,
                            fontSize = SIZES[textSize.coerceIn(0, 2)].sp,
                            lineHeight = (SIZES[textSize.coerceIn(0, 2)] * 1.55f).sp,
                            color = when {
                                isCurrent -> c.text
                                read -> c.text3
                                else -> c.text2
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) c.primarySoft else c.surface)
                                .selectable(selected = isCurrent, role = Role.Button, onClick = { onTap(i) })
                                .semantics { if (isCurrent) stateDescription = "Trecho atual" }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            if (!follow && current >= 0) {
                AppButton(
                    "Voltar ao trecho atual",
                    { follow = true },
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    small = true,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // A−  A  A+ (lembrado para todos os livros)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            listOf("A−" to "Letra menor", "A" to "Letra média", "A+" to "Letra maior").forEachIndexed { i, (label, desc) ->
                val on = i == textSize
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) c.primarySoft else c.surface)
                        .selectable(selected = on, role = Role.RadioButton) { vm.setTextSize(i) }
                        .semantics { contentDescription = desc }
                        .heightIn(min = 40.dp)
                        .width(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = (13 + i * 3).sp, color = if (on) c.accent else c.text2, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
