package com.hubwise.books.ui.main

import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.ButtonKind
import com.hubwise.books.ui.components.ProgressLine
import com.hubwise.books.domain.remainingAtSpeedSec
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.progress
import com.hubwise.books.domain.statusLabel
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.ui.narration.SpeedStepper
import com.hubwise.books.ui.narration.VoicePicker
import com.hubwise.books.ui.narration.rememberVoicePreview
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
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
fun PlayerTab(vm: AppViewModel, onOpenLibrary: () -> Unit, onOpenDetails: (String) -> Unit) {
    val c = HubWiseTheme.colors
    val book by vm.playerBook.collectAsStateWithLifecycle()
    TabPage("Player") {
        val b = book
        if (b == null) {
            EmptyState(
                AppIcons.Headphones,
                "Nada tocando agora",
                "Escolha um livro na Biblioteca para começar a ouvir.",
            ) { AppButton("Ir para a Biblioteca", onOpenLibrary, small = true) }
            return@TabPage
        }
        // Provisório até o A5: mostra o livro carregado, sem áudio ainda.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            BookCover(b.title, b.author, b.cover, width = 176.dp)
            Spacer(Modifier.height(20.dp))
            Text(b.title, style = MaterialTheme.typography.titleLarge, color = c.text, textAlign = TextAlign.Center)
            Text(b.author, style = MaterialTheme.typography.bodyLarge, color = c.text2)
            Spacer(Modifier.height(8.dp))
            Text(
                "Capítulo ${b.position.chapterIndex + 1} de ${b.chapters.size} · ${b.chapters.getOrNull(b.position.chapterIndex)?.title.orEmpty()}",
                style = MaterialTheme.typography.labelMedium,
                color = c.accent,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            ProgressLine(b.progress)
            Spacer(Modifier.height(6.dp))
            Text("${b.statusLabel} · faltam ${formatDuration(b.remainingAtSpeedSec)}", style = MaterialTheme.typography.labelSmall, color = c.text2)
            Spacer(Modifier.height(20.dp))
            Text(
                "Livro pronto no player. O áudio, os controles e a reprodução em segundo plano chegam no incremento A5.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(14.dp),
            )
            Spacer(Modifier.height(16.dp))
            AppButton("Ver detalhes", { onOpenDetails(b.id) }, kind = ButtonKind.SECONDARY, small = true)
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
    val preview = rememberVoicePreview()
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
        Text("Narração padrão", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(4.dp))
        Text("Os próximos livros já chegam com esta voz e velocidade.", style = MaterialTheme.typography.bodyMedium, color = c.text2)
        Spacer(Modifier.height(12.dp))
        val voice = prefs?.defaultVoice ?: VoiceId.SANTA
        val speed = prefs?.defaultSpeed ?: 1f
        Text("Voz padrão", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        // cada toque grava só o que mudou (voz OU velocidade): toques rápidos não se desfazem
        VoicePicker(selected = voice, playing = preview.playing, onSelect = { vm.setDefaultVoice(it) }, onPreview = { preview.toggle(it, speed) })
        Spacer(Modifier.height(16.dp))
        Text("Velocidade padrão", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        SpeedStepper(speed, label = "velocidade padrão") { next ->
            preview.stop()
            vm.stepDefaultSpeed(if (next > speed) +1 else -1)
        }

        Spacer(Modifier.height(24.dp))
        Text("Sobre", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        Text("HubWise Books $version", style = MaterialTheme.typography.bodyLarge, color = c.text)
        Text(
            "Vozes: Santa (Kokoro, Apache 2.0), Faber e Cadu (Piper, dados de treino CC0). " +
                "Fonte Montserrat (SIL Open Font License) · Ícones Lucide (ISC) · jsoup (MIT) · PdfBox-Android (Apache 2.0)",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
    }
}

