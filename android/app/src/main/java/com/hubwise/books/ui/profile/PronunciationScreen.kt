package com.hubwise.books.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.data.PronunciationRepository
import com.hubwise.books.narration.Narrator
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.ConfirmDialog
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * A7 · H1 — Perfil → Pronúncia.
 * Cadastrar "como a palavra deve soar" (escrito do jeito que se fala, decisão D1),
 * ouvir antes de salvar, editar e apagar. Vale para todos os livros (D2).
 */
@Composable
fun PronunciationScreen(vm: AppViewModel, onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    val items by vm.pronunciationItems.collectAsStateWithLifecycle()
    val previewing by vm.previewing.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var word by rememberSaveable { mutableStateOf("") }
    var sayAs by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.text3,
        focusedLabelColor = c.accent,
        unfocusedLabelColor = c.text2,
        cursorColor = c.primary,
    )

    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.ArrowLeft, "Voltar", onBack)
            Text("Pronúncia", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Ensine a voz a falar nomes e palavras do jeito certo. Escreva como se fala; vale para todos os livros.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
        Spacer(Modifier.height(16.dp))

        // ---- formulário: nova palavra ou edição ----
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).padding(16.dp)) {
            Text(
                if (editingId == null) "Nova palavra" else "Editar palavra",
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = word,
                onValueChange = { word = it },
                label = { Text("Palavra no livro") },
                placeholder = { Text("Ex.: Wax") },
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = sayAs,
                onValueChange = { sayAs = it },
                label = { Text("Como deve soar") },
                placeholder = { Text("Ex.: Uéks") },
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    when (previewing) {
                        Narrator.Preview.PREPARING -> "Preparando a voz…"
                        Narrator.Preview.SPEAKING -> "Falando…"
                        Narrator.Preview.IDLE -> "Ouvir"
                    },
                    { vm.previewPronunciation(sayAs) },
                    kind = ButtonKind.SECONDARY,
                    small = true,
                    icon = AppIcons.Play,
                    enabled = sayAs.isNotBlank() && previewing == Narrator.Preview.IDLE,
                )
                AppButton(
                    "Salvar",
                    {
                        vm.savePronunciation(editingId, word, sayAs) {
                            editingId = null
                            word = ""
                            sayAs = ""
                        }
                    },
                    small = true,
                    enabled = word.isNotBlank() && sayAs.isNotBlank(),
                )
                if (editingId != null) {
                    AppButton(
                        "Cancelar",
                        {
                            editingId = null
                            word = ""
                            sayAs = ""
                        },
                        kind = ButtonKind.TONAL,
                        small = true,
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("No dicionário (${items.size})", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        if (items.size > 10) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar palavra") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
        val shown = items.filter { query.isBlank() || it.word.contains(query.trim(), ignoreCase = true) || it.sayAs.contains(query.trim(), ignoreCase = true) }
        if (items.isEmpty()) {
            Text(
                "Nenhuma palavra ainda. Comece pelos nomes que a voz fala estranho.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
            )
        }
        shown.forEach { item -> PronunciationRow(item, previewing != Narrator.Preview.IDLE, onPlay = { vm.previewPronunciation(item.sayAs) }, onEdit = {
            editingId = item.id
            word = item.word
            sayAs = item.sayAs
        }, onDelete = { removing = item.id }) }
        Spacer(Modifier.height(24.dp))
    }

    val target = items.firstOrNull { it.id == removing }
    if (target != null) {
        ConfirmDialog(
            title = "Tirar “${target.word}” do dicionário?",
            message = "A voz volta a ler a palavra como está escrita.",
            confirmLabel = "Tirar",
            onConfirm = {
                vm.deletePronunciation(target.id, target.word)
                removing = null
            },
            onDismiss = { removing = null },
            danger = true,
        )
    }
}

@Composable
private fun PronunciationRow(
    item: PronunciationRepository.Item,
    previewing: Boolean,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = HubWiseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.word, style = MaterialTheme.typography.labelLarge, color = c.text)
            Text("soa como “${item.sayAs}”", style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
        IconAction(AppIcons.Play, "Ouvir ${item.word}", onPlay, enabled = !previewing)
        Spacer(Modifier.width(2.dp))
        IconAction(AppIcons.Pencil, "Editar ${item.word}", onEdit)
        IconAction(AppIcons.Trash, "Tirar ${item.word} do dicionário", onDelete)
    }
}
