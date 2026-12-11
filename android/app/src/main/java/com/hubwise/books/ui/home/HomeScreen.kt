package com.hubwise.books.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.Discover
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.progress
import com.hubwise.books.domain.progressExact
import com.hubwise.books.domain.remainingAtSpeedSec
import com.hubwise.books.domain.statusLabel
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.ProgressLine
import com.hubwise.books.ui.components.SectionHeader
import com.hubwise.books.ui.theme.HubWiseTheme
import kotlin.math.roundToInt

/*
 * Início (Home.tsx). Ordem pensada para quem abre o app para OUVIR:
 * 1. Continue ouvindo  2. Transformar um livro novo
 * 3. Minha biblioteca  4. Descubra (domínio público)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenDetails: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onListened: () -> Unit,
    onImport: () -> Unit,
) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val resume by vm.continueListening.collectAsStateWithLifecycle()
    var discoverId by rememberSaveable { mutableStateOf<String?>(null) }
    val list = books

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        // UX 2.0 · topo: saudação, o dia de hoje (minutos e sequência) e "+" para importar
        val stats by vm.stats.collectAsStateWithLifecycle()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val name = prefs?.userName.orEmpty()
                Text(if (name.isEmpty()) "Olá!" else "Olá, $name!", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
                val st = stats
                val today = st?.todaySec ?: 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) { },
                ) {
                    Icon(AppIcons.Clock, contentDescription = null, tint = c.text3, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (today < 60) "Nada ouvido hoje" else "${com.hubwise.books.ui.profile.formatListened(today)} hoje",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.text2,
                    )
                    if ((st?.streakDays ?: 0) > 0) {
                        Spacer(Modifier.width(12.dp))
                        Icon(AppIcons.Flame, contentDescription = null, tint = c.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (st!!.streakDays == 1) "1 dia seguido" else "${st.streakDays} dias seguidos",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.text2,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.primaryFill)
                    .clickable(role = Role.Button, onClick = onImport)
                    .semantics { contentDescription = "Importar livro" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Plus, contentDescription = null, tint = c.onPrimary)
            }
        }
        Spacer(Modifier.height(16.dp))

        // 1. Continue ouvindo (some com a biblioteca vazia)
        if (list?.isEmpty() != true) SectionHeader("Continue ouvindo")
        val current = resume?.firstOrNull()
        when {
            list == null || resume == null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.primary)
            }
            // primeira abertura (sem livros de exemplo): o convite "Transforme seu livro" logo abaixo já leva a importar
            list.isEmpty() -> Unit
            current == null -> Box(Modifier.clip(RoundedCornerShape(20.dp)).background(c.surface)) {
                EmptyState(
                    AppIcons.Headphones,
                    "Nada em andamento",
                    "Quando você começar um livro, ele aparece aqui para continuar de onde parou.",
                ) { AppButton("Abrir biblioteca", onOpenLibrary, kind = ButtonKind.TONAL, icon = AppIcons.Library, small = true) }
            }
            else -> Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .padding(16.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = "Ver detalhes") { onOpenDetails(current.id) }
                        .semantics(mergeDescendants = true) { contentDescription = "Ver detalhes de ${current.title}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(current.title, current.author, current.cover, bookId = current.id, width = 104.dp, showText = false, decorative = true)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(current.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(current.author, style = MaterialTheme.typography.labelSmall, color = c.text2)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            current.chapters.getOrNull(current.position.chapterIndex)?.fullTitle.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ProgressLine(current.progress)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${(current.progressExact * 100).roundToInt()}% · faltam ${formatDuration(current.remainingAtSpeedSec)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.text2,
                        modifier = Modifier.weight(1f),
                    )
                    AppButton("Continuar", { if (vm.listen(current.id)) onListened() }, icon = AppIcons.Headphones, small = true)
                }
            }
        }

        // MEL-01 · o próximo da fila (não começa sozinho)
        // aparece quando o livro do Player terminou
        val playing by vm.playerBook.collectAsStateWithLifecycle()
        val next = list?.let { com.hubwise.books.domain.nextInQueue(it) }
        if (next != null && playing?.completed == true) {
            Spacer(Modifier.height(12.dp))
            com.hubwise.books.ui.books.NextInQueueCard(
                next,
                com.hubwise.books.domain.queuePosition(list, next.id),
                onStart = { if (vm.startNext(next.id)) onListened() },
            )
        }

        // 2. Converter um livro novo — o banner grande só aparece enquanto não há livro importado
        // (depois disso o "+" do topo basta)
        val imported = list?.any { it.sourceHash != null }
        if (imported == false) {
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.primarySoft)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(c.primaryFill), contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Sparkles, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Transforme seu livro em audiobook", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.semantics { heading() })
                    Text("PDF, EPUB ou TXT, narrado com a voz que você escolher.", style = MaterialTheme.typography.labelSmall, color = c.text2)
                }
            }
            Spacer(Modifier.height(12.dp))
            AppButton(
                "Importar livro",
                onImport,
                Modifier.fillMaxWidth(),
                icon = AppIcons.BookPlus,
            )
        }
        }

        // 3. Minha biblioteca
        Spacer(Modifier.height(12.dp))
        val shelf = list.orEmpty().take(8)
        // biblioteca vazia: o convite de cima já leva a importar (sem repetir aqui)
        if (shelf.isNotEmpty()) {
            SectionHeader("Minha biblioteca", actionLabel = "Ver tudo", onAction = onOpenLibrary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(shelf, key = { it.id }) { b ->
                    Column(
                        Modifier
                            .width(108.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { onOpenDetails(b.id) }
                            .semantics(mergeDescendants = true) { },
                    ) {
                        BookCover(b.title, b.author, b.cover, bookId = b.id, width = 108.dp, decorative = true)
                        Spacer(Modifier.height(8.dp))
                        Text(b.title, style = MaterialTheme.typography.labelMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(b.statusLabel, style = MaterialTheme.typography.labelSmall, color = c.text2, maxLines = 1)
                    }
                }
            }
        }

        // 4. Descubra: fora até ter o catálogo com o texto das obras (MEL-04, depois do lançamento)
        if (SHOW_DISCOVER) {
        Spacer(Modifier.height(12.dp))
        SectionHeader("Descubra")
        Text("Clássicos em domínio público, livres para ouvir.", style = MaterialTheme.typography.labelSmall, color = c.text2)
        Spacer(Modifier.height(8.dp))
        val discover = Discover.available(list.orEmpty())
        if (discover.isEmpty()) {
            Text("Você já adicionou todas as sugestões. Novas obras chegam em breve.", style = MaterialTheme.typography.bodyLarge, color = c.text2)
        } else {
            discover.forEach { d ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .clickable(role = Role.Button) { discoverId = d.id }
                        .semantics(mergeDescendants = true) { }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(d.title, d.author, d.cover, bookId = d.id, width = 52.dp, showText = false, decorative = true)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.title, style = MaterialTheme.typography.labelLarge, color = c.text)
                        Text("${d.author} · ${d.year}", style = MaterialTheme.typography.labelSmall, color = c.text2)
                    }
                    Icon(AppIcons.Plus, contentDescription = null, tint = c.accent)
                }
            }
        }
        }
        Spacer(Modifier.height(24.dp))
    }

    // folha do Descubra
    Discover.all.firstOrNull { it.id == discoverId }?.let { d ->
        ModalBottomSheet(
            onDismissRequest = { discoverId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surface,
        ) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
                Text(d.title, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text("${d.author} · ${d.year} · ${d.pages} páginas", style = MaterialTheme.typography.bodyMedium, color = c.text2)
                Spacer(Modifier.height(16.dp))
                Row {
                    BookCover(d.title, d.author, d.cover, bookId = d.id, width = 96.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.blurb, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        Spacer(Modifier.height(8.dp))
                        Text("Entra como “Aguardando narração”: você escolhe a voz antes de ouvir.", style = MaterialTheme.typography.labelSmall, color = c.text2)
                    }
                }
                Spacer(Modifier.height(20.dp))
                AppButton(
                    "Adicionar à biblioteca",
                    {
                        discoverId = null
                        vm.addFromDiscover(d)
                    },
                    Modifier.fillMaxWidth(),
                    icon = AppIcons.Plus,
                )
            }
        }
    }
}

/**
 * Descubra fica escondido: as edições digitais gratuitas dos clássicos estão na ortografia
 * antiga e a voz pronunciaria errado. Volta com o catálogo bom (MEL-04).
 */
private const val SHOW_DISCOVER = false
