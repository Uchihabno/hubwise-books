package com.hubwise.books.ui.main

import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.narration.NarratorPhase
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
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
fun ProfileTab(vm: AppViewModel, onOpenPronunciation: () -> Unit = {}) {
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
    val stats by vm.stats.collectAsStateWithLifecycle()
    val dictionary by vm.pronunciationItems.collectAsStateWithLifecycle()
    TabPage("Perfil") {
        // A7 · H2 — o seu tempo ouvindo
        Text("Seu tempo ouvindo", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        stats?.let { com.hubwise.books.ui.profile.StatsSection(it) }
        Spacer(Modifier.height(24.dp))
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
        val voice = prefs?.defaultVoice ?: VoiceId.FABER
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

        Spacer(Modifier.height(16.dp))
        // A7 · H1 — dicionário de pronúncia
        com.hubwise.books.ui.profile.ProfileLink(
            "Pronúncia",
            if (dictionary.isEmpty()) "Ensine a voz a falar nomes do jeito certo" else "${dictionary.size} palavra(s) no dicionário",
            onOpenPronunciation,
        )

        Spacer(Modifier.height(24.dp))
        Text("Sobre", style = MaterialTheme.typography.labelMedium, color = c.text3)
        Spacer(Modifier.height(8.dp))
        Text("HubWise Books $version", style = MaterialTheme.typography.bodyLarge, color = c.text)
        Text(
            "Voz Faber (Piper, MIT; dados de treino CC0), gerada no celular pelo sherpa-onnx (Apache 2.0), " +
                "onnxruntime (MIT) e espeak-ng (GPL-3.0). Voz Santa (Kokoro, Apache 2.0). " +
                "Fonte Montserrat (SIL Open Font License) · Ícones Lucide (ISC) · jsoup (MIT) · PdfBox-Android (Apache 2.0)",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
    }
}

