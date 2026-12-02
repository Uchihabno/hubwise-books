package com.hubwise.books.ui.importer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.totalSec
import com.hubwise.books.importer.ImportErrorKind
import com.hubwise.books.importer.ImportProcessor
import com.hubwise.books.importer.ImportWorker
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.ConfirmDialog
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.components.ProgressLine
import com.hubwise.books.ui.theme.HubWiseTheme
import java.util.UUID

/*
 * Telas da importação (ImportBook.tsx e Processing.tsx do protótipo):
 *   Importar → seletor de arquivos do Android → Processando → Livro importado
 */

@Composable
private fun FlowTopBar(title: String, onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconAction(AppIcons.ArrowLeft, "Voltar", onBack)
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.semantics { heading() })
    }
}

@Composable
fun ImportScreen(vm: AppViewModel, onBack: () -> Unit, onStarted: (UUID) -> Unit, onOpenDetails: (String) -> Unit) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val starting by vm.importStarting.collectAsStateWithLifecycle()
    val started by vm.startedImport.collectAsStateWithLifecycle()
    // a importação começou: vai para Processando (funciona mesmo se a tela girou durante a cópia)
    LaunchedEffect(started) {
        started?.let { id ->
            vm.consumeStartedImport()
            onStarted(id)
        }
    }
    // seletor de arquivos do sistema (Storage Access Framework): o app só lê o arquivo escolhido
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.startImport(uri)
    }
    val recent = books.orEmpty().filter { it.sourceHash != null }.sortedByDescending { it.importedAt }.take(3)

    Column(Modifier.fillMaxSize().background(c.bg)) {
        FlowTopBar("Importar livro", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(c.primarySoft), contentAlignment = Alignment.Center) {
                    Icon(AppIcons.BookPlus, contentDescription = null, tint = c.primary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("Escolha um livro para ouvir", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(6.dp))
                Text(
                    "Toque para selecionar um arquivo PDF, EPUB ou TXT do seu celular.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text2,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                if (starting) {
                    CircularProgressIndicator(color = c.primary, modifier = Modifier.semantics { contentDescription = "Abrindo o arquivo" })
                } else {
                    AppButton("Selecionar arquivo", { picker.launch(vm.importMimeTypes) }, Modifier.fillMaxWidth(), icon = AppIcons.Plus)
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Funciona melhor com", style = MaterialTheme.typography.labelMedium, color = c.text2)
            Spacer(Modifier.height(8.dp))
            listOf(
                "PDF com texto (não escaneado)",
                "EPUB sem proteção contra cópia (DRM)",
                "TXT em UTF-8, UTF-16 ou Windows (ANSI)",
            ).forEach { tip ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(tip, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
            }

            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Importados recentemente", style = MaterialTheme.typography.labelMedium, color = c.text2, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(8.dp))
                recent.forEach { b ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onOpenDetails(b.id) }
                            .semantics(mergeDescendants = true) { }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookCover(b.title, b.author, b.cover, bookId = b.id, width = 44.dp, showText = false, decorative = true)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(b.title, style = MaterialTheme.typography.labelLarge, color = c.text)
                            Text("${b.format.name} · ${com.hubwise.books.domain.mainChapterCount(b.chapters)} capítulos", style = MaterialTheme.typography.labelSmall, color = c.text2)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ProcessingScreen(
    vm: AppViewModel,
    workId: UUID,
    onClose: () -> Unit,
    onChooseAnother: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onListened: () -> Unit = {},
) {
    val c = HubWiseTheme.colors
    val info by remember(workId) { vm.observeImport(workId) }.collectAsStateWithLifecycle(initialValue = null)
    val books by vm.books.collectAsStateWithLifecycle()
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    // pediu para cancelar: espera o resultado real antes de fechar (pode já ter terminado)
    var cancelling by rememberSaveable { mutableStateOf(false) }
    // o WorkManager apaga tarefas antigas (~1 dia): se a tarefa não aparece, é "não encontrada"
    var firstLoad by remember { mutableStateOf(true) }
    LaunchedEffect(workId) {
        delay(1500)
        firstLoad = false
    }

    val state = info?.state
    val notFound = info == null && !firstLoad
    val running = !notFound && (state == null || state == WorkInfo.State.ENQUEUED || state == WorkInfo.State.RUNNING || state == WorkInfo.State.BLOCKED)
    // enquanto roda, etapa e nome vêm do "progresso"; depois de terminar, do resultado
    val data = if (running) info?.progress else info?.outputData
    val step = data?.getInt(ImportWorker.KEY_STEP, 0) ?: 0
    val fileName = data?.getString(ImportWorker.KEY_NAME)?.ifBlank { null }
    val bookId = info?.outputData?.getString(ImportWorker.KEY_BOOK)
    val duplicateId = info?.outputData?.getString(ImportWorker.KEY_DUPLICATE)
    val coverUpdated = info?.outputData?.getBoolean(ImportWorker.KEY_COVER_UPDATED, false) == true
    val textRestored = info?.outputData?.getBoolean(ImportWorker.KEY_TEXT_RESTORED, false) == true
    val restructured = info?.outputData?.getBoolean(ImportWorker.KEY_RESTRUCTURED, false) == true
    val error = info?.outputData?.getString(ImportWorker.KEY_ERROR)?.let { e -> ImportErrorKind.entries.firstOrNull { it.name == e } }
        ?: if (state == WorkInfo.State.FAILED) ImportErrorKind.CORRUPTED else null
    val cancelled = state == WorkInfo.State.CANCELLED
    val book = books.orEmpty().firstOrNull { it.id == bookId }
    val duplicateBook = books.orEmpty().firstOrNull { it.id == duplicateId }

    // depois de pedir o cancelamento: cancelou de fato → fecha; já tinha terminado → mostra o resultado
    LaunchedEffect(cancelling, state) {
        if (cancelling && state == WorkInfo.State.CANCELLED) onClose()
        if (cancelling && state != null && state.isFinished && state != WorkInfo.State.CANCELLED) {
            cancelling = false
            if (bookId != null) vm.notify("A importação já tinha terminado. O livro está na biblioteca.")
        }
    }
    // ao terminar, o título recebe o foco (o TalkBack anuncia o livro importado)
    val resultFocus = remember { FocusRequester() }
    LaunchedEffect(book != null) {
        if (book != null) runCatching { resultFocus.requestFocus() }
    }

    // enquanto processa, o voltar pede confirmação (T49)
    BackHandler(enabled = running) { confirmCancel = true }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        FlowTopBar(if (book != null) "Livro importado" else "Processando") { if (running) confirmCancel = true else onClose() }
        if (notFound) {
            Column(Modifier.padding(20.dp)) {
                Notice("Importação não encontrada", "Ela terminou há muito tempo ou foi removida. Confira sua biblioteca.", error = false) {
                    AppButton("Voltar", onClose, Modifier.fillMaxWidth())
                }
            }
            return@Column
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            if (book == null && duplicateId == null) {
                Spacer(Modifier.height(8.dp))
                Text(fileName ?: "Preparando o arquivo…", style = MaterialTheme.typography.labelLarge, color = c.text)
                Spacer(Modifier.height(12.dp))
                val done = if (running) step else if (error != null) step else ImportProcessor.STEPS.size
                ProgressLine((done + if (running) 0.5f else 0f) / ImportProcessor.STEPS.size)
                Spacer(Modifier.height(16.dp))
                ImportProcessor.STEPS.forEachIndexed { i, label ->
                    val st = when {
                        i < step || (!running && error == null && !cancelled) -> "concluída"
                        i == step && error != null -> "com erro"
                        i == step && running -> "em andamento"
                        else -> "pendente"
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .semantics(mergeDescendants = true) {
                                stateDescription = st
                                if (st == "em andamento") liveRegion = LiveRegionMode.Polite
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(
                                when (st) {
                                    "concluída" -> c.success.copy(alpha = 0.18f)
                                    "com erro" -> c.error.copy(alpha = 0.18f)
                                    "em andamento" -> c.primarySoft
                                    else -> c.surface2
                                },
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (st) {
                                "concluída" -> Icon(AppIcons.Check, null, tint = c.success, modifier = Modifier.size(15.dp))
                                "com erro" -> Icon(AppIcons.Close, null, tint = c.error, modifier = Modifier.size(15.dp))
                                "em andamento" -> CircularProgressIndicator(Modifier.size(14.dp), color = c.primary, strokeWidth = 2.dp)
                                else -> Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = c.text3)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (st == "pendente") c.text3 else c.text)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            when {
                running && cancelling -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Cancelando…", style = MaterialTheme.typography.labelLarge, color = c.text2)
                }

                running -> AppButton("Cancelar", { confirmCancel = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)

                book != null -> {
                    // resumo (H5)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(8.dp))
                        BookCover(book.title, book.author, book.cover, bookId = book.id, width = 140.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            book.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = c.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .focusRequester(resultFocus)
                                .focusable()
                                .semantics {
                                    heading()
                                    liveRegion = LiveRegionMode.Polite
                                },
                        )
                        Text(book.author, style = MaterialTheme.typography.bodyLarge, color = c.text2)
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat("Capítulos", "${com.hubwise.books.domain.mainChapterCount(book.chapters)}")
                            Stat("Páginas", "${book.pages}")
                            Stat("Duração estimada", formatDuration(book.totalSec))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Pronto para ouvir com a voz ${book.voice.label}, gerada no seu celular.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text2,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        AppButton(
                            "Ouvir",
                            { if (vm.listen(book.id)) onListened() else vm.notify(com.hubwise.books.ui.books.NOT_READY_MESSAGE) },
                            Modifier.fillMaxWidth(),
                            icon = AppIcons.Play,
                        )
                        Spacer(Modifier.height(10.dp))
                        AppButton("Ver detalhes", { onOpenDetails(book.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcons.BookOpen)
                    }
                }

                duplicateId != null -> Column {
                    Spacer(Modifier.height(8.dp))
                    if (fileName != null) Text(fileName, style = MaterialTheme.typography.labelLarge, color = c.text)
                    Spacer(Modifier.height(16.dp))
                    Notice(
                    title = when {
                        textRestored -> "Livro pronto para ouvir de novo"
                        restructured -> "Capítulos atualizados"
                        coverUpdated -> "Capa atualizada"
                        else -> "Este livro já está na sua biblioteca"
                    },
                    message = if (restructured && !textRestored) {
                        "Os capítulos de “${duplicateBook?.title ?: "o livro"}” agora estão organizados como no sumário do livro. O seu progresso continua igual."
                    } else if (textRestored) {
                        "“${duplicateBook?.title ?: "O livro"}” voltou a ter o texto. O seu progresso continua igual."
                    } else if (coverUpdated) {
                        "“${duplicateBook?.title ?: "O livro"}” ganhou a capa do arquivo. O seu progresso continua igual."
                    } else {
                        duplicateBook?.let { "“${it.title}” foi importado antes. Você pode abrir o livro que já existe." }
                            ?: "Esse arquivo foi importado antes. Você pode abrir o livro que já existe."
                    },
                    error = false,
                ) {
                    AppButton("Abrir livro", { onOpenDetails(duplicateId) }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    AppButton("Escolher outro arquivo", onChooseAnother, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                    }
                }

                error != null -> Notice(error.title, error.message, error = true) {
                    AppButton("Escolher outro arquivo", onChooseAnother, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    AppButton("Voltar", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                }

                cancelled -> Notice("Importação cancelada", "O arquivo não foi adicionado à biblioteca.", error = false) {
                    AppButton("Escolher outro arquivo", onChooseAnother, Modifier.fillMaxWidth())
                }

                // concluiu mas o livro ainda não chegou na lista (milissegundos)
                else -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.primary) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmCancel) {
        ConfirmDialog(
            title = "Cancelar a importação?",
            message = "O arquivo não será adicionado à biblioteca.",
            confirmLabel = "Cancelar importação",
            dismissLabel = "Continuar",
            danger = true,
            onDismiss = { confirmCancel = false },
            onConfirm = {
                confirmCancel = false
                cancelling = true
                vm.cancelImport(workId)
            },
        )
    }
}

@Composable
private fun Stat(label: String, value: String) {
    val c = HubWiseTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) { }) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.text2)
    }
}

@Composable
private fun Notice(title: String, message: String, error: Boolean, actions: @Composable () -> Unit) {
    val c = HubWiseTheme.colors
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (error) c.error.copy(alpha = 0.12f) else c.primarySoft)
                .padding(16.dp)
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Assertive
                    contentDescription = "$title. $message"
                },
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = if (error) c.error else c.text)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = c.text)
        }
        Spacer(Modifier.height(16.dp))
        actions()
    }
}
