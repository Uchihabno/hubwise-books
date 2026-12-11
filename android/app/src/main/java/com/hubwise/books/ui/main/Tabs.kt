package com.hubwise.books.ui.main

import androidx.compose.runtime.getValue

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Abas ainda provisórias: Player (o áudio chega no A5) e Perfil
 * (completo no A7). Início, Biblioteca e Detalhes têm telas próprias.
 */

@Composable
private fun TabPage(title: String, content: @Composable () -> Unit) {
    val c = HubWiseTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            // a barra de status já vem descontada pelo Scaffold (MainScaffold)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(16.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun ProfileTab(
    vm: AppViewModel,
    onOpenPronunciation: () -> Unit = {},
    onOpenNarration: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
) {
    val c = HubWiseTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val dark = (prefs?.theme ?: ThemeMode.DARK) == ThemeMode.DARK
    val stats by vm.stats.collectAsStateWithLifecycle()
    val dictionary by vm.pronunciationItems.collectAsStateWithLifecycle()
    TabPage("Perfil") {
        // A7 · H2 — o seu tempo ouvindo
        Text("Seu tempo ouvindo", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        stats?.let { com.hubwise.books.ui.profile.StatsSection(it) }

        // UX 2.0 · grupos: Ouvir (voz padrão, pronúncia) e App (tema, sobre)
        Spacer(Modifier.height(24.dp))
        Text("Ouvir", style = MaterialTheme.typography.labelMedium, color = c.text3, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        val voice = prefs?.defaultVoice ?: VoiceId.FABER
        val speed = prefs?.defaultSpeed ?: 1f
        com.hubwise.books.ui.profile.ProfileLink(
            "Voz e velocidade padrão",
            "${voice.label} · ${com.hubwise.books.domain.formatSpeed(speed)} nos próximos livros",
            onOpenNarration,
        )
        Spacer(Modifier.height(8.dp))
        com.hubwise.books.ui.profile.ProfileLink(
            "Pronúncia",
            if (dictionary.isEmpty()) "Ensine a voz a falar nomes do jeito certo" else "${dictionary.size} palavra(s) no dicionário",
            onOpenPronunciation,
        )

        Spacer(Modifier.height(24.dp))
        Text("App", style = MaterialTheme.typography.labelMedium, color = c.text3, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        // MEL-06 · nome da saudação
        var editName by rememberSaveable { mutableStateOf(false) }
        val name = prefs?.userName.orEmpty()
        com.hubwise.books.ui.profile.ProfileLink(
            "Seu nome",
            if (name.isEmpty()) "Toque para dizer como quer ser chamado" else "$name · aparece na saudação do Início",
            { editName = true },
        )
        if (editName) {
            NameDialog(name, onSave = { vm.setUserName(it); editName = false }, onDismiss = { editName = false })
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface)
                // a linha inteira é a chave: toque em qualquer lugar, e o TalkBack lê "Tema escuro, ligado"
                .toggleable(value = dark, role = Role.Switch) { on -> vm.setTheme(if (on) ThemeMode.DARK else ThemeMode.LIGHT) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Tema escuro", style = MaterialTheme.typography.labelLarge, color = c.text)
                Text("Recomendado para ouvir à noite", style = MaterialTheme.typography.bodyMedium, color = c.text2)
            }
            Switch(
                checked = dark,
                onCheckedChange = null, // quem responde ao toque é a linha
                colors = SwitchDefaults.colors(
                    checkedTrackColor = c.primaryFill,
                    checkedThumbColor = c.onPrimary,
                    uncheckedTrackColor = c.surface3,
                    uncheckedThumbColor = c.text2,
                    uncheckedBorderColor = c.text3,
                ),
            )
        }
        Spacer(Modifier.height(8.dp))
        com.hubwise.books.ui.profile.ProfileLink("Sobre e licenças", "Versão, privacidade e créditos", onOpenAbout)
    }
}

/** MEL-06 · trocar (ou apagar) o nome da saudação — mesma folha do "Editar informações" */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun NameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val c = HubWiseTheme.colors
    var text by rememberSaveable { mutableStateOf(current) }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text("Como podemos te chamar?", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text("Fica só neste celular. Deixe vazio para o Início mostrar apenas “Olá!”.", style = MaterialTheme.typography.bodyMedium, color = c.text2)
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= com.hubwise.books.data.MAX_NAME) text = it },
                label = { Text("Nome") },
                singleLine = true,
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.text3,
                    focusedLabelColor = c.accent,
                    unfocusedLabelColor = c.text2,
                    cursorColor = c.primary,
                ),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onSave(text) }),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            com.hubwise.books.ui.components.AppButton("Salvar", { onSave(text) }, Modifier.fillMaxWidth())
        }
    }
}
