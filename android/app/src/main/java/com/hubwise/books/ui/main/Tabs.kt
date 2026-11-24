package com.hubwise.books.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.BookStatus
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.progress
import com.hubwise.books.domain.remainingSec
import com.hubwise.books.domain.statusLabel
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Conteúdo PROVISÓRIO das abas no A1: prova que os dados reais do
 * banco e das preferências chegam às telas. O design completo de
 * Início, Biblioteca e Detalhes vem no A2; Player no A5; Perfil no A7.
 */

@Composable
private fun TabPage(title: String, content: @Composable () -> Unit) {
    val c = HubWiseTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            // a barra de status já vem descontada pelo Scaffold (MainScaffold)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = HubWiseTheme.colors.primary)
    }
}

@Composable
fun HomeTab(vm: AppViewModel, onOpenLibrary: () -> Unit) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    val resume by vm.continueListening.collectAsStateWithLifecycle()
    val list = resume
    TabPage("Olá, Bruno!") {
        Text("Continue ouvindo", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(12.dp))
        when {
            books == null || list == null -> Loading()
            list.isEmpty() -> Text("Nenhum livro em andamento.", style = MaterialTheme.typography.bodyLarge, color = c.text2)
            else -> {
                val b = list.first()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(b.title, b.author, b.cover, width = 64.dp, showText = false, decorative = true)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(b.author, style = MaterialTheme.typography.bodyMedium, color = c.text2)
                        Spacer(Modifier.height(8.dp))
                        ProgressBar(b)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${b.statusLabel} · faltam ${formatDuration(b.remainingSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.text3,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onOpenLibrary,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.surface2, contentColor = c.text),
        ) { Text("Ver biblioteca", style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun ProgressBar(b: Book) {
    val c = HubWiseTheme.colors
    LinearProgressIndicator(
        progress = { b.progress },
        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
        color = if (b.completed) c.success else c.primary,
        trackColor = c.surface3,
        gapSize = 0.dp, // barra contínua, como no protótipo
        drawStopIndicator = {},
    )
}

@Composable
fun LibraryTab(vm: AppViewModel) {
    val c = HubWiseTheme.colors
    val books by vm.books.collectAsStateWithLifecycle()
    TabPage("Biblioteca") {
        val list = books
        if (list == null) {
            Loading()
            return@TabPage
        }
        Text(if (list.size == 1) "1 livro" else "${list.size} livros", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.id }) { b ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(b.title, b.author, b.cover, width = 52.dp, showText = false, decorative = true)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(b.author, style = MaterialTheme.typography.bodyMedium, color = c.text2)
                        Spacer(Modifier.height(6.dp))
                        if (b.status == BookStatus.READY) ProgressBar(b)
                        Spacer(Modifier.height(4.dp))
                        Text(b.statusLabel, style = MaterialTheme.typography.labelSmall, color = c.text3)
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerTab(onOpenLibrary: () -> Unit) {
    val c = HubWiseTheme.colors
    TabPage("Player") {
        Column(
            Modifier.fillMaxWidth().padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(88.dp).clip(CircleShape).background(c.primarySoft), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Headphones, contentDescription = null, tint = c.primary, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Nada tocando agora", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(8.dp))
            Text(
                "Escolha um livro na Biblioteca para começar a ouvir. O player completo chega no incremento A5.",
                style = MaterialTheme.typography.bodyLarge,
                color = c.text2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onOpenLibrary,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryFill, contentColor = c.onPrimary),
            ) { Text("Ir para a Biblioteca", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun ProfileTab(vm: AppViewModel) {
    val c = HubWiseTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val dark = (prefs?.theme ?: ThemeMode.DARK) == ThemeMode.DARK
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            .orEmpty()
    }
    TabPage("Perfil") {
        Text("Aparência", style = MaterialTheme.typography.labelMedium, color = c.text3)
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
        Spacer(Modifier.height(24.dp))
        Text("Sobre", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        Text("HubWise Books $version", style = MaterialTheme.typography.bodyLarge, color = c.text)
        Text(
            "Fonte Montserrat (SIL Open Font License) · Ícones Lucide (ISC)",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
    }
}

