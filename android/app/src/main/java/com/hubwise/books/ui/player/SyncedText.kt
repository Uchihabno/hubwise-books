package com.hubwise.books.ui.player

import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * A6 · texto sincronizado (protótipo: SyncedText em Player.tsx).
 * MEL-02: o texto aparece como no livro — parágrafos com recuo e o título do
 * capítulo destacado — e o trecho que a voz lê fica marcado DENTRO do
 * parágrafo. Rolagem acompanha a voz; tocar numa frase leva a leitura até ela.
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
    /** false durante o preparo da voz: tocar num trecho não recomeça o preparo */
    enabled: Boolean = true,
    /** sem trecho salvo: posição estimada no capítulo (0 a 1) */
    estimate: Float? = null,
    /** UX 2.0: ocupa a altura que sobrar (modo texto do Player) e o A−/A/A+ aparece só quando pedido */
    modifier: Modifier = Modifier,
    fill: Boolean = false,
    showSizes: Boolean = true,
    onTap: (Int) -> Unit,
) {
    val c = HubWiseTheme.colors
    // o texto vem do arquivo: lido fora da thread principal
    var parts by remember(bookId, chapter) { mutableStateOf<List<com.hubwise.books.narration.Segment>?>(null) }
    LaunchedEffect(bookId, chapter) {
        parts = withContext(Dispatchers.IO) { vm.chapterSegments(bookId, chapter) }
    }
    // parágrafos do livro: cada um sabe quais trechos tem e onde cada trecho começa no texto
    val paras = remember(parts) { parts?.let { buildParagraphs(it) }.orEmpty() }
    val paraOf = remember(paras) { IntArray(parts?.size ?: 0).also { a -> paras.forEachIndexed { pi, p -> p.segments.forEach { a[it] = pi } } } }
    // medidas de cada parágrafo (para rolar até a linha da frase); refeitas ao mudar o tamanho da letra
    val layouts = remember(paras, textSize) { HashMap<Int, androidx.compose.ui.text.TextLayoutResult>() }
    val tap by androidx.compose.runtime.rememberUpdatedState(onTap)
    val padTop = with(LocalDensity.current) { 6.dp.toPx() }
    val padStart = with(LocalDensity.current) { 8.dp.toPx() }
    val headTop = with(LocalDensity.current) { 12.dp.toPx() }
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

    // o dedo rolou o texto (e a lista de fato andou): a rolagem automática para (H3.2)
    LaunchedEffect(list) {
        var startAt = 0 to 0
        list.interactionSource.interactions.collect {
            when (it) {
                is DragInteraction.Start -> startAt = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
                is DragInteraction.Stop -> if (startAt != (list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset)) follow = false
            }
        }
    }
    // acompanha a voz: o trecho atual fica visível, com um pouco de contexto acima.
    // Na primeira vez de cada capítulo, vai direto (sem animar desde o topo).
    var placed by remember(bookId, chapter) { mutableStateOf(false) }
    val shown = parts // o que esta composição desenhou (o efeito não lê um texto mais novo que os parágrafos)
    LaunchedEffect(current, follow, shown, textSize) {
        val p = shown
        if (!follow || current < 0 || p.isNullOrEmpty() || paraOf.size != p.size) return@LaunchedEffect
        val target = current.coerceAtMost(p.lastIndex)
        val pi = paraOf[target]
        // a linha onde o trecho começa (parágrafos longos: a frase atual pode estar no meio)
        fun offset(): Int {
            val l = layouts[pi] ?: return -gap.toInt()
            val start = paras[pi].starts[paras[pi].segments.indexOf(target)]
            val headPad = if (paras[pi].heading) headTop else 0f
            return (headPad + padTop + l.getLineTop(l.getLineForOffset(start.coerceAtMost(l.layoutInput.text.length))) - gap).toInt()
        }
        if (noMotion || !placed) {
            list.scrollToItem(pi, offset())
            androidx.compose.runtime.withFrameNanos { }
            list.scrollToItem(pi, offset()) // agora com o parágrafo medido
            placed = true
        } else {
            val measured = layouts.containsKey(pi)
            list.animateScrollToItem(pi, offset())
            // parágrafo ainda não medido (fora da tela): corrige para a linha da frase
            if (!measured) {
                androidx.compose.runtime.withFrameNanos { }
                list.scrollToItem(pi, offset())
            }
        }
    }
    // altura proporcional à tela: os controles cabem sem rolar a página por cima do texto
    val boxHeight = (LocalConfiguration.current.screenHeightDp * 0.42f).coerceIn(220f, 420f).dp

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (fill) Modifier.weight(1f) else Modifier.height(boxHeight))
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
                    // com o botão "Voltar ao trecho atual" visível, o último trecho não fica escondido
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 14.dp, bottom = if (!follow) 64.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(paras) { pi, para ->
                        val size = SIZES[textSize.coerceIn(0, 2)]
                        val hasCurrent = current in para.segments
                        // só muda quando a frase atual entra, anda dentro ou sai deste parágrafo
                        val rel = when {
                            current < 0 -> -2
                            current < para.segments.first() -> -1
                            current > para.segments.last() -> Int.MAX_VALUE
                            else -> current
                        }
                        val annotated = remember(para, rel, c) { androidx.compose.ui.text.buildAnnotatedString {
                            append(para.text)
                            para.segments.forEachIndexed { k, seg ->
                                val start = para.starts[k]
                                val end = start + p[seg].text.length
                                // o título mantém a cor de destaque; só ganha o fundo quando é o trecho atual
                                val style = when {
                                    seg == current -> androidx.compose.ui.text.SpanStyle(background = c.primarySoft)
                                    current >= 0 && seg < current && !para.heading -> androidx.compose.ui.text.SpanStyle(color = c.text3)
                                    else -> null
                                }
                                style?.let { addStyle(it, start, end) }
                            }
                        } }
                        Text(
                            annotated,
                            fontSize = (if (para.heading) size * 1.35f else size.toFloat()).sp,
                            lineHeight = ((if (para.heading) size * 1.35f else size.toFloat()) * 1.55f).sp,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                // recuo de primeira linha, como no livro; o título fica centralizado
                                textIndent = if (para.heading || para.continued) null else androidx.compose.ui.text.style.TextIndent(firstLine = (size * 1.4f).sp),
                                textAlign = if (para.heading) TextAlign.Center else TextAlign.Start,
                            ),
                            fontFamily = com.hubwise.books.ui.theme.Literata,
                            fontWeight = if (para.heading) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (para.heading) c.accent else c.text,
                            onTextLayout = { layouts[pi] = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (para.heading) 12.dp else 0.dp, bottom = if (para.heading) 10.dp else 0.dp)
                                .clip(RoundedCornerShape(8.dp))
                                // tocar numa frase leva a leitura até ela
                                .pointerInput(para, enabled) {
                                    detectTapGestures { pos ->
                                        if (!enabled) return@detectTapGestures
                                        val l = layouts[pi] ?: return@detectTapGestures
                                        val off = l.getOffsetForPosition(androidx.compose.ui.geometry.Offset(pos.x - padStart, pos.y - padTop))
                                        val k = para.starts.indexOfLast { it <= off }.coerceAtLeast(0)
                                        tap(para.segments[k])
                                    }
                                }
                                // TalkBack: um parágrafo por vez, com a ação "Ouvir a partir deste parágrafo"
                                .semantics {
                                    if (enabled) onClick(label = "Ouvir a partir deste parágrafo") { tap(para.segments.first()); true }
                                    if (hasCurrent) stateDescription = "Trecho atual neste parágrafo"
                                    if (para.heading) heading()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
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
        if (showSizes) Spacer(Modifier.height(8.dp))
        // A−  A  A+ (lembrado para todos os livros)
        if (showSizes) Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            listOf("A−" to "Letra menor", "A" to "Letra média", "A+" to "Letra maior").forEachIndexed { i, (label, desc) ->
                val on = i == textSize
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) c.primarySoft else c.surface)
                        .selectable(selected = on, role = Role.RadioButton) { vm.setTextSize(i) }
                        .semantics { contentDescription = desc }
                        .heightIn(min = 48.dp)
                        .width(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = (13 + i * 3).sp, color = if (on) c.accent else c.text2, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** MEL-02 · um parágrafo do livro: texto e os trechos (índices) que ele contém, com o início de cada um */
private class Paragraph(val text: String, val heading: Boolean, val segments: List<Int>, val starts: List<Int>, val continued: Boolean = false)

private fun buildParagraphs(parts: List<com.hubwise.books.narration.Segment>): List<Paragraph> {
    val out = ArrayList<Paragraph>()
    var i = 0
    while (i < parts.size) {
        val pi = parts[i].paragraph
        val segs = ArrayList<Int>()
        val starts = ArrayList<Int>()
        val sb = StringBuilder()
        // parágrafo enorme (página inteira de PDF): vira mais de um bloco na tela, sem travar o desenho
        while (i < parts.size && parts[i].paragraph == pi && (sb.length < 1500 || segs.isEmpty())) {
            if (sb.isNotEmpty()) sb.append(' ')
            starts += sb.length
            sb.append(parts[i].text)
            segs += i
            i++
        }
        val continued = out.isNotEmpty() && parts[out.last().segments.last()].paragraph == pi
        out += Paragraph(sb.toString(), parts[segs.first()].heading, segs, starts, continued)
    }
    return out
}
