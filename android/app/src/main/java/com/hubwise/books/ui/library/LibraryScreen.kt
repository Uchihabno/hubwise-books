package com.hubwise.books.ui.library

import com.hubwise.books.domain.readingStatus
import com.hubwise.books.ui.components.StatusBadge
import com.hubwise.books.ui.components.StatusColors
import com.hubwise.books.ui.components.statusSpoken
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.LibraryFilter
import com.hubwise.books.domain.LibrarySort
import com.hubwise.books.domain.LibraryView
import com.hubwise.books.domain.activeFilter
import com.hubwise.books.domain.filterBooks
import com.hubwise.books.domain.filterChips
import com.hubwise.books.domain.isStarted
import com.hubwise.books.domain.progress
import com.hubwise.books.domain.sortBooks
import com.hubwise.books.domain.statusLabel
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.books.BookActionsHost
import com.hubwise.books.ui.books.rememberBookActions
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppChip
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.components.ProgressLine
import com.hubwise.books.ui.components.SheetRow
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Biblioteca (Library.tsx): busca sem acento, chips de filtro,
 * ordenação, grade ou lista e menu ⋮ por livro.
 * Visualização, ordenação e filtro ficam salvos (DataStore).
 * A busca NÃO fica salva: ao abrir de novo, a lista vem completa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: AppViewModel, onOpenDetails: (String) -> Unit, onListened: () -> Unit, onImport: () -> Unit) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    // a busca NÃO fica salva: ao trocar de aba e voltar, a lista aparece completa (como no protótipo)
    var query by remember { mutableStateOf("") }
    var sortOpen by rememberSaveable { mutableStateOf(false) }
    val actions = rememberBookActions()

    val all = books
    val p = prefs
    if (all == null || p == null) {
        Column(Modifier.fillMaxSize().background(c.bg), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(64.dp))
            CircularProgressIndicator(color = c.primary)
        }
        return
    }
    val chips = filterChips(all)
    val filter = activeFilter(p.libraryFilter, all)
    // MEL-01: o filtro "Na fila" mostra a fila na ordem dela (a ordenação escolhida não vale ali)
    val inQueue = filter == LibraryFilter.Status(com.hubwise.books.domain.ReadingStatus.QUEUED)
    val shown = remember(all, query, filter, p.librarySort) {
        val f = filterBooks(all, query, filter)
        if (inQueue) com.hubwise.books.domain.queueOf(f) else sortBooks(f, p.librarySort)
    }
    val queue = remember(all) { com.hubwise.books.domain.queueOf(all).mapIndexed { i, b -> b.id to i + 1 }.toMap() }
    val grid = p.libraryView == LibraryView.GRID

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (grid) 2 else 1),
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(if (grid) 20.dp else 10.dp),
    ) {
        // cabeçalho: título + ações
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Biblioteca", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.weight(1f).semantics { heading() })
                IconAction(AppIcons.Plus, "Importar livro", onImport)
                IconAction(AppIcons.Sort, "Ordenar", { sortOpen = true })
                IconAction(
                    if (grid) AppIcons.List else AppIcons.Grid,
                    if (grid) "Mostrar em lista" else "Mostrar em grade",
                    { vm.setLibraryView(if (grid) LibraryView.LIST else LibraryView.GRID) },
                )
            }
        }
        item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar por título ou autor", style = MaterialTheme.typography.bodyLarge) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconAction(AppIcons.Close, "Limpar busca", { query = "" }) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.surface,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedPlaceholderColor = c.text3,
                    unfocusedPlaceholderColor = c.text3,
                    focusedLeadingIconColor = c.text2,
                    unfocusedLeadingIconColor = c.text2,
                    cursorColor = c.primary,
                ),
                modifier = Modifier.fillMaxWidth().testTag("busca"),
            )
        }
        item(key = "chips", span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("filtros")) {
                items(chips, key = { it.key }) { f ->
                    AppChip(
                        label = when (f) {
                            LibraryFilter.All -> "Todos"
                            LibraryFilter.Favorites -> "Favoritos"
                            is LibraryFilter.Of -> f.category.label
                            is LibraryFilter.Status -> if (f.status == com.hubwise.books.domain.ReadingStatus.READ) "Lidos" else f.status.label
                        },
                        selected = f == filter,
                        onClick = { vm.setLibraryFilter(f) },
                        dot = (f as? LibraryFilter.Status)?.let { com.hubwise.books.ui.components.StatusColors.of(it.status) },
                    )
                }
            }
        }
        if (shown.isNotEmpty()) {
            item(key = "count", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "${if (shown.size == 1) "1 livro" else "${shown.size} livros"} · ${if (inQueue) "na ordem da fila" else p.librarySort.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.text2,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        when {
            all.isEmpty() -> item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    AppIcons.Sparkles,
                    "Sua biblioteca está vazia",
                    "Importe um PDF, EPUB ou TXT, ou adicione um clássico pelo Descubra, na tela Início.",
                ) {
                    AppButton(
                        "Importar livro",
                        onImport,
                        kind = ButtonKind.TONAL,
                        small = true,
                    )
                }
            }
            shown.isEmpty() && filter is LibraryFilter.Status && query.isEmpty() -> item(key = "none-status", span = { GridItemSpan(maxLineSpan) }) {
                val (title, text) = when (filter.status) {
                    com.hubwise.books.domain.ReadingStatus.QUEUED -> "A fila está vazia" to "No menu ⋮ de um livro, toque em “Adicionar à fila” para escolher o que ouvir em seguida."
                    com.hubwise.books.domain.ReadingStatus.WANT -> "Nada em Quero ler" to "No menu ⋮ de um livro, toque em “Quero ler” para guardar para depois."
                    com.hubwise.books.domain.ReadingStatus.READING -> "Nenhum livro em andamento" to "Os livros entram aqui sozinhos quando você começa a ouvir."
                    else -> "Nenhum livro lido ainda" to "Os livros entram aqui sozinhos quando você termina de ouvir."
                }
                EmptyState(StatusColors.icon(filter.status) ?: AppIcons.Library, title, text) {
                    AppButton("Ver todos", { vm.setLibraryFilter(LibraryFilter.All) }, kind = ButtonKind.TONAL, small = true)
                }
            }
            shown.isEmpty() -> item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(AppIcons.SearchX, "Nenhum livro encontrado", "Tente outro título ou autor, ou limpe os filtros.") {
                    AppButton(
                        "Limpar filtros",
                        {
                            query = ""
                            vm.setLibraryFilter(LibraryFilter.All)
                        },
                        kind = ButtonKind.TONAL,
                        small = true,
                    )
                }
            }
            else -> items(shown, key = { it.id }) { b ->
                if (grid) {
                    BookTile(b, queue[b.id], onOpen = { onOpenDetails(b.id) }, onMore = { actions.openMenu(b.id) })
                } else {
                    BookRow(b, queue[b.id], onOpen = { onOpenDetails(b.id) }, onMore = { actions.openMenu(b.id) })
                }
            }
        }
    }

    if (sortOpen) {
        ModalBottomSheet(
            onDismissRequest = { sortOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surface,
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp).selectableGroup()) {
                Text("Ordenar por", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                LibrarySort.entries.forEach { s ->
                    SheetRow(
                        s.label,
                        {
                            vm.setLibrarySort(s)
                            sortOpen = false
                        },
                        trailing = if (s == p.librarySort) AppIcons.Check else null,
                        role = Role.RadioButton,
                        selected = s == p.librarySort,
                    )
                }
            }
        }
    }

    BookActionsHost(actions, vm, all, onListened = onListened, onOpenDetails = onOpenDetails)
}

@Composable
private fun BookTile(book: Book, queuePos: Int?, onOpen: () -> Unit, onMore: () -> Unit) {
    val rs = book.readingStatus
    val spoken = statusSpoken(rs, queuePos)?.let { "$it. " }.orEmpty()
    val c = HubWiseTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        // capa, barra, título e situação formam UM botão (tocar no título também abre)
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onOpen)
                .clearAndSetSemantics { contentDescription = "${book.title}, ${book.author}. $spoken${book.statusLabel}" },
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                BookCover(book.title, book.author, book.cover, bookId = book.id, width = maxWidth, decorative = true)
                // embaixo à esquerda: no alto ficam autor e título da capa
                StatusBadge(rs, Modifier.align(Alignment.BottomStart).padding(6.dp), queuePos = queuePos)
            }
            if (book.status == BookStatus.READY && !book.completed && book.isStarted) {
                Spacer(Modifier.height(8.dp))
                ProgressLine(book.progress, thin = true)
            }
            Spacer(Modifier.height(8.dp))
            Text(book.title, style = MaterialTheme.typography.labelMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(book.statusLabel, style = MaterialTheme.typography.labelSmall, color = if (book.status == BookStatus.READY) c.text2 else c.warning)
        }
        IconAction(AppIcons.More, "Mais ações: ${book.title}", onMore, tint = c.text2, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun BookRow(book: Book, queuePos: Int?, onOpen: () -> Unit, onMore: () -> Unit) {
    val c = HubWiseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(book.title, book.author, book.cover, bookId = book.id, width = 52.dp, showText = false, decorative = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.labelSmall, color = c.text2)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(book.readingStatus, queuePos = queuePos, showLabel = true)
                    if (book.readingStatus != com.hubwise.books.domain.ReadingStatus.NONE) Spacer(Modifier.width(8.dp))
                    Text(book.statusLabel, style = MaterialTheme.typography.labelSmall, color = if (book.status == BookStatus.READY) c.text3 else c.warning)
                }
            }
        }
        IconAction(AppIcons.More, "Mais ações: ${book.title}", onMore, tint = c.text2)
    }
}
