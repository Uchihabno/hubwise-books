package com.hubwise.books.ui.books

import com.hubwise.books.domain.ReadingStatus
import com.hubwise.books.domain.Shelf
import com.hubwise.books.domain.queueOf
import com.hubwise.books.domain.readingStatus
import androidx.compose.runtime.getValue

import androidx.compose.runtime.setValue

import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.Category
import com.hubwise.books.domain.ChapterTap
import com.hubwise.books.domain.chapterTap
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppChip
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.ConfirmDialog
import com.hubwise.books.ui.components.SheetRow
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Ações sobre um livro, iguais na Biblioteca e nos Detalhes
 * (useBookActions.tsx do protótipo): ouvir, ver detalhes, favoritar,
 * editar e remover — com as folhas e diálogos já prontos.
 *
 * Uso numa tela:
 *   val actions = rememberBookActions()
 *   ... actions.openMenu(book.id) ...
 *   BookActionsHost(actions, vm, books, onListened = ..., ...)
 *
 * O que está aberto fica guardado com rememberSaveable: girar a tela
 * não fecha o menu nem perde o que foi digitado.
 */

@Stable
class BookActionsState {
    var menuId by mutableStateOf<String?>(null)
    var editId by mutableStateOf<String?>(null)
    var removeId by mutableStateOf<String?>(null)
    var restartId by mutableStateOf<String?>(null)

    /** livro e capítulo aguardando confirmação para ouvir dali */
    var chapterAsk by mutableStateOf<Pair<String, Int>?>(null)

    fun openMenu(id: String) {
        menuId = id
    }

    companion object {
        /** Ensina o Compose a guardar e restaurar este estado (ex.: ao girar a tela). */
        val Saver: Saver<BookActionsState, Any> = listSaver(
            save = { listOf(it.menuId, it.editId, it.removeId, it.restartId, it.chapterAsk?.first, it.chapterAsk?.second) },
            restore = { v ->
                BookActionsState().apply {
                    menuId = v[0] as String?
                    editId = v[1] as String?
                    removeId = v[2] as String?
                    restartId = v[3] as String?
                    val book = v[4] as String?
                    val ch = v[5] as Int?
                    chapterAsk = if (book != null && ch != null) book to ch else null
                }
            },
        )
    }
}

/** livro do Descubra/exemplo: não tem o texto da obra para a voz ler */
const val NOT_READY_MESSAGE = "Este livro de exemplo não tem o texto da obra. Importe um PDF, EPUB ou TXT para ouvir com a voz do app."

@Composable
fun rememberBookActions(): BookActionsState = rememberSaveable(saver = BookActionsState.Saver) { BookActionsState() }

/**
 * Ouvir um livro, com a regra dos capítulos (T40):
 * - livro sem texto (exemplo do Descubra): explica num aviso (UX 2.0: a tela Narração saiu);
 * - capítulo atual ou livro novo: carrega e chama onListened (abre o Player);
 * - outro capítulo de um livro já começado: pede confirmação.
 */
fun BookActionsState.listen(vm: AppViewModel, book: Book, chapterIndex: Int? = null, onListened: () -> Unit) {
    if (book.status != BookStatus.READY) {
        vm.notify(NOT_READY_MESSAGE)
        return
    }
    if (chapterIndex == null) {
        if (vm.listen(book.id)) onListened()
        return
    }
    when (book.chapterTap(chapterIndex)) {
        ChapterTap.RESUME -> if (vm.listen(book.id)) onListened()
        ChapterTap.START_HERE -> if (vm.listen(book.id, chapterIndex)) onListened()
        ChapterTap.ASK_CONFIRM -> chapterAsk = book.id to chapterIndex
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookActionsHost(
    actions: BookActionsState,
    vm: AppViewModel,
    books: List<Book>,
    onListened: () -> Unit,
    onOpenDetails: ((String) -> Unit)?,
    onRemoved: (() -> Unit)? = null,
) {
    val c = HubWiseTheme.colors
    fun find(id: String?) = books.firstOrNull { it.id == id }

    // UX 2.0 · "Trocar capa": imagem da galeria (seletor do sistema, sem pedir permissão)
    val context = androidx.compose.ui.platform.LocalContext.current
    var coverFor by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val pickCover = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val id = coverFor
        coverFor = null
        if (uri == null || id == null) return@rememberLauncherForActivityResult
        // no escopo do ViewModel: sair da tela no meio não deixa a capa gravada sem aviso
        vm.viewModelScope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        // até 15 MB: foto de câmera cabe; arquivo enorme não trava o app
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(64 * 1024)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > 15 * 1024 * 1024) return@runCatching false
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    } ?: return@runCatching false
                    com.hubwise.books.ui.components.Covers.store?.saveCover(id, bytes) == true
                }.getOrDefault(false)
            }
            if (ok) com.hubwise.books.ui.components.Covers.changed()
            vm.notify(if (ok) "Capa atualizada." else "Não deu para usar essa imagem. Tente outra.")
        }
    }

    // ---- menu ⋮ ----
    find(actions.menuId)?.let { b ->
        ModalBottomSheet(
            onDismissRequest = { actions.menuId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surface,
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.padding(horizontal = 24.dp))
                Text(b.author, style = MaterialTheme.typography.bodyMedium, color = c.text2, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(8.dp))
                // fecha o menu e já abre o próximo passo
                fun then(fn: () -> Unit) {
                    actions.menuId = null
                    fn()
                }
                if (b.status == BookStatus.READY) {
                    SheetRow(if (b.completed) "Ouvir de novo" else "Ouvir", { then { actions.listen(vm, b, onListened = onListened) } }, AppIcons.Headphones)
                }
                if (onOpenDetails != null) SheetRow("Ver detalhes", { then { onOpenDetails(b.id) } }, AppIcons.BookOpen)
                SheetRow(
                    if (b.favorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                    { then { vm.toggleFavorite(b.id) } },
                    if (b.favorite) AppIcons.HeartFilled else AppIcons.Heart,
                )
                // MEL-01 · Quero ler / Na fila: só para livros que ainda não começaram
                val rs = b.readingStatus
                if (rs == ReadingStatus.NONE || rs == ReadingStatus.WANT || rs == ReadingStatus.QUEUED) {
                    if (rs == ReadingStatus.QUEUED) {
                        val q = queueOf(books)
                        val pos = q.indexOfFirst { it.id == b.id }
                        if (pos > 0) SheetRow("Subir na fila", { then { vm.moveInQueue(b.id, -1) } }, AppIcons.ArrowUp)
                        if (pos in 0 until q.lastIndex) SheetRow("Descer na fila", { then { vm.moveInQueue(b.id, +1) } }, AppIcons.ArrowDown)
                        SheetRow("Tirar da fila", { then { vm.setShelf(b.id, Shelf.NONE) } }, AppIcons.ListOrdered)
                    } else {
                        SheetRow("Adicionar à fila", { then { vm.setShelf(b.id, Shelf.QUEUE) } }, AppIcons.ListOrdered)
                    }
                    if (rs == ReadingStatus.WANT) {
                        SheetRow("Tirar de Quero ler", { then { vm.setShelf(b.id, Shelf.NONE) } }, AppIcons.Bookmark)
                    } else {
                        SheetRow("Quero ler", { then { vm.setShelf(b.id, Shelf.WANT) } }, AppIcons.Bookmark)
                    }
                }
                SheetRow("Editar informações", { then { actions.editId = b.id } }, AppIcons.Pencil)
                SheetRow(
                    "Trocar capa",
                    {
                        then {
                            coverFor = b.id
                            pickCover.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        }
                    },
                    AppIcons.Image,
                )
                SheetRow("Remover da biblioteca", { then { actions.removeId = b.id } }, AppIcons.Trash, danger = true)
            }
        }
    }

    // ---- editar ----
    find(actions.editId)?.let { b -> EditSheet(b, onDismiss = { actions.editId = null }, onSave = { t, a, cat -> vm.editBook(b.id, t, a, cat) }) }

    // ---- remover ----
    find(actions.removeId)?.let { b ->
        ConfirmDialog(
            title = "Remover da biblioteca?",
            message = "“${b.title}” e o progresso salvo serão removidos deste aparelho. Essa ação não pode ser desfeita.",
            confirmLabel = "Remover",
            danger = true,
            onDismiss = { actions.removeId = null },
            onConfirm = {
                actions.removeId = null
                vm.removeBook(b.id)
                onRemoved?.invoke()
            },
        )
    }

    // ---- recomeçar ----
    find(actions.restartId)?.let { b ->
        ConfirmDialog(
            title = "Recomeçar o livro?",
            message = "O progresso de “${b.title}” volta para o início do capítulo 1.",
            confirmLabel = "Recomeçar",
            onDismiss = { actions.restartId = null },
            onConfirm = {
                actions.restartId = null
                vm.restart(b.id)
            },
        )
    }

    // ---- ouvir a partir de outro capítulo ----
    actions.chapterAsk?.let { (id, ch) ->
        val b = find(id) ?: return@let
        ConfirmDialog(
            title = "Ouvir a partir deste capítulo?",
            message = "“${b.title}” passa a continuar do início de “${b.chapters.getOrNull(ch)?.displayTitle.orEmpty()}”. O ponto onde você parou será substituído.",
            confirmLabel = "Ouvir daqui",
            onDismiss = { actions.chapterAsk = null },
            onConfirm = {
                actions.chapterAsk = null
                if (vm.listen(id, ch)) onListened()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditSheet(book: Book, onDismiss: () -> Unit, onSave: (String, String, Category) -> Boolean) {
    val c = HubWiseTheme.colors
    var title by rememberSaveable(book.id) { mutableStateOf(book.title) }
    var author by rememberSaveable(book.id) { mutableStateOf(book.author) }
    var category by rememberSaveable(book.id) { mutableStateOf(book.category) }
    var tried by rememberSaveable(book.id) { mutableStateOf(false) }
    val titleError = tried && title.isBlank()
    val authorError = tried && author.isBlank()
    fun save() {
        tried = true
        if (onSave(title, author, category)) onDismiss()
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.text3,
        focusedLabelColor = c.accent,
        unfocusedLabelColor = c.text2,
        cursorColor = c.primary,
        errorBorderColor = c.error,
        errorLabelColor = c.error,
        errorSupportingTextColor = c.error,
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text("Editar informações", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                isError = titleError,
                supportingText = if (titleError) ({ Text("Informe o título") }) else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("Autor") },
                isError = authorError,
                supportingText = if (authorError) ({ Text("Informe o autor") }) else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }), // Enter salva
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Text("Categoria", style = MaterialTheme.typography.labelMedium, color = c.text2)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { cat -> AppChip(cat.label, category == cat, { category = cat }) }
            }
            Spacer(Modifier.height(20.dp))
            AppButton("Salvar", { save() }, Modifier.fillMaxWidth())
        }
    }
}
