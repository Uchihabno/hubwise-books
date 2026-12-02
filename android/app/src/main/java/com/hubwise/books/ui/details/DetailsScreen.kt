package com.hubwise.books.ui.details

import com.hubwise.books.domain.readingStatus
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.chapterGroups
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.ChapterState
import com.hubwise.books.domain.chapterState
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.formatSpeed
import com.hubwise.books.domain.isStarted
import com.hubwise.books.domain.mainActionLabel
import com.hubwise.books.domain.progress
import com.hubwise.books.domain.progressExact
import com.hubwise.books.domain.remainingAtSpeedSec
import com.hubwise.books.domain.totalSec
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.books.BookActionsHost
import com.hubwise.books.ui.books.listen
import com.hubwise.books.ui.books.rememberBookActions
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.components.ProgressLine
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlin.math.roundToInt

/*
 * Detalhes do livro (BookDetails.tsx). Abre por cima da Início ou da
 * Biblioteca e mantém a barra inferior. Ação principal muda com o
 * estado: Ouvir / Continuar / Ouvir de novo / Sem narração.
 */
@Composable
fun DetailsScreen(vm: AppViewModel, bookId: String, onBack: () -> Unit, onListened: () -> Unit) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val actions = rememberBookActions()
    val all = books.orEmpty()
    val book = all.firstOrNull { it.id == bookId }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        // barra do topo
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.ArrowLeft, "Voltar", onBack)
            Spacer(Modifier.weight(1f))
            if (book != null) {
                // chave liga/desliga: o TalkBack lê "Favorito, ligado"
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .toggleable(value = book.favorite, role = Role.Switch) { vm.toggleFavorite(book.id) }
                        .semantics { contentDescription = "Favorito" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (book.favorite) AppIcons.HeartFilled else AppIcons.Heart,
                        contentDescription = null,
                        tint = if (book.favorite) c.accent else c.text,
                    )
                }
                IconAction(AppIcons.More, "Mais ações", { actions.openMenu(book.id) })
            }
        }
        if (books == null) return@Column
        if (book == null) {
            EmptyState(AppIcons.BookX, "Livro não encontrado", "Ele pode ter sido removido da biblioteca.") {
                AppButton("Voltar", onBack, kind = ButtonKind.TONAL, small = true)
            }
            return@Column
        }
        DetailsBody(book, com.hubwise.books.domain.queuePosition(all, book.id), onListen = { ch -> actions.listen(vm, book, ch, onListened) }, onRestart = { actions.restartId = book.id })
    }

    // depois de remover, volta para a tela anterior
    BookActionsHost(actions, vm, all, onListened = onListened, onOpenDetails = null, onRemoved = onBack)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsBody(book: Book, queuePos: Int?, onListen: (Int?) -> Unit, onRestart: () -> Unit) {
    val c = HubWiseTheme.colors
    val ready = book.status == BookStatus.READY
    val started = book.isStarted
    val progressText = when {
        !ready -> "Livro de exemplo, sem texto para ler. Importe um PDF, EPUB ou TXT para ouvir."
        book.completed -> "Concluído. Você ouviu o livro inteiro."
        started -> "${book.chapters.getOrNull(book.position.chapterIndex)?.fullTitle ?: "Capítulo ${book.position.chapterIndex + 1}"} · ${(book.progressExact * 100).roundToInt()}% · " +
            "faltam ${formatDuration(book.remainingAtSpeedSec)} em ${formatSpeed(book.speed)}"
        else -> "Ainda não iniciado · ${formatDuration(book.totalSec)} no total"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BookCover(book.title, book.author, book.cover, bookId = book.id, width = 168.dp)
        Spacer(Modifier.height(20.dp))
        Text(book.title, style = MaterialTheme.typography.titleLarge, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(book.author, style = MaterialTheme.typography.bodyLarge, color = c.text2, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        // informações: categoria · formato · páginas · duração
        // quebra a linha em telas estreitas
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.semantics(mergeDescendants = true) { },
        ) {
            listOfNotNull(
                book.category.label,
                book.format.name,
                if (book.pages > 0) "${book.pages} páginas" else null,
                formatDuration(book.totalSec),
            ).forEach { info ->
                Text(
                    info,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.text2,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.surface2).padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // MEL-01 · status de leitura (cor + ícone + nome)
        val rs = book.readingStatus
        if (rs != com.hubwise.books.domain.ReadingStatus.NONE) {
            val pos = queuePos
            Spacer(Modifier.height(12.dp))
            com.hubwise.books.ui.components.StatusBadge(
                rs,
                Modifier.clearAndSetSemantics { contentDescription = "Status: ${com.hubwise.books.ui.components.statusSpoken(rs, pos)}" },
                queuePos = pos,
                showLabel = true,
            )
        }

        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth()) {
            if (ready) {
                ProgressLine(book.progress, done = book.completed)
                Spacer(Modifier.height(8.dp))
            }
            Text(progressText, style = MaterialTheme.typography.labelSmall, color = if (ready) c.text2 else c.warning)
        }

        Spacer(Modifier.height(20.dp))
        AppButton(book.mainActionLabel, { onListen(null) }, Modifier.fillMaxWidth(), icon = if (ready) AppIcons.Headphones else AppIcons.Info)
        if (ready && started && !book.completed) {
            Spacer(Modifier.height(10.dp))
            AppButton("Recomeçar", onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcons.Restart)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (ready) "Voz ${book.voice.label} · ${formatSpeed(book.speed)}" else "Voz escolhida: ${book.voice.label} · ${formatSpeed(book.speed)} (aguardando geração)",
            style = MaterialTheme.typography.labelSmall,
            color = c.text2,
        )

        Spacer(Modifier.height(24.dp))
        Text(
            "Capítulos",
            style = MaterialTheme.typography.titleMedium,
            color = c.text,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        // MEL-03: como no sumário do livro — partes como títulos, começo do livro recolhido
        var showFront by remember(book.id) { mutableStateOf(book.chapters.getOrNull(book.position.chapterIndex)?.front == true && book.isStarted) }
        for (group in chapterGroups(book.chapters)) {
            if (group.front) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { showFront = !showFront }
                        .semantics(mergeDescendants = true) { stateDescription = if (showFront) "aberto" else "fechado" }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Início do livro (${group.indices.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text2,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(if (showFront) AppIcons.ChevronUp else AppIcons.ChevronDown, contentDescription = null, tint = c.text2, modifier = Modifier.size(18.dp))
                }
                if (!showFront) continue
            } else if (group.label != null) {
                Text(
                    group.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = c.accent,
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
                )
            }
        for (i in group.indices) {
            val ch = book.chapters[i]
            val st = book.chapterState(i)
            val stateText = when (st) {
                ChapterState.DONE -> "ouvido"
                ChapterState.CURRENT -> "em andamento"
                ChapterState.TODO -> "não ouvido"
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (st == ChapterState.CURRENT) c.primarySoft else c.bg)
                    .clickable(role = Role.Button) { onListen(i) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${ch.fullTitle}, ${formatDuration(ch.durationSec)}"
                        stateDescription = stateText
                    }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when (st) {
                                ChapterState.DONE -> c.success.copy(alpha = 0.18f)
                                ChapterState.CURRENT -> c.primaryFill
                                ChapterState.TODO -> c.surface2
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (st) {
                        ChapterState.DONE -> Icon(AppIcons.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                        ChapterState.CURRENT -> Box(Modifier.size(8.dp).clip(CircleShape).background(c.onPrimary))
                        ChapterState.TODO -> Box(Modifier.size(6.dp).clip(CircleShape).background(c.text3))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    ch.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (st == ChapterState.DONE) c.text2 else c.text,
                    modifier = Modifier.weight(1f),
                )
                Text(formatDuration(ch.durationSec), style = MaterialTheme.typography.labelSmall, color = c.text3)
            }
        }
        }
        Spacer(Modifier.height(24.dp))
    }
}
