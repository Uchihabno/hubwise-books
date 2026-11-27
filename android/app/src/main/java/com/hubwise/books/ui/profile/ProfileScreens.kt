package com.hubwise.books.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.VoiceId
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.narration.SpeedStepper
import com.hubwise.books.ui.narration.VoicePicker
import com.hubwise.books.ui.narration.rememberVoicePreview
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * UX 2.0 · sub-telas do Perfil: "Voz e velocidade padrão" (o que a tela
 * Narração fazia para os próximos livros) e "Sobre e licenças".
 */

@Composable
private fun SubPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val c = HubWiseTheme.colors
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.ArrowLeft, "Voltar", onBack)
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        }
        Spacer(Modifier.height(8.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun DefaultNarrationScreen(vm: AppViewModel, onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val preview = rememberVoicePreview()
    val voice = prefs?.defaultVoice ?: VoiceId.FABER
    val speed = prefs?.defaultSpeed ?: 1f
    SubPage("Voz e velocidade padrão", onBack) {
        Text(
            "Os próximos livros já chegam com esta voz e velocidade. Para mudar um livro que já está tocando, use os atalhos do Player.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
        Spacer(Modifier.height(16.dp))
        Text("Voz padrão", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        // cada toque grava só o que mudou (voz OU velocidade): toques rápidos não se desfazem
        VoicePicker(selected = voice, playing = preview.playing, onSelect = { vm.setDefaultVoice(it) }, onPreview = { preview.toggle(it, speed) })
        Text("Toque no ▶ para ouvir uma prévia gravada com a própria voz.", style = MaterialTheme.typography.labelSmall, color = c.text2)
        Spacer(Modifier.height(20.dp))
        Text("Velocidade padrão", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        SpeedStepper(speed, label = "velocidade padrão") { next ->
            preview.stop()
            vm.stepDefaultSpeed(if (next > speed) +1 else -1)
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    SubPage("Sobre e licenças", onBack) {
        Text("HubWise Books $version", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text("Conhecimento que acompanha você.", style = MaterialTheme.typography.bodyMedium, color = c.text2)
        if (com.hubwise.books.ui.expired.TestExpiryGate.isTestBuild()) {
            Text(
                "Versão de teste · válida até ${com.hubwise.books.ui.expired.TestExpiryGate.expiresLabel()}",
                style = MaterialTheme.typography.labelMedium,
                color = c.accent,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "A voz é gerada no seu celular, sem internet. Seus livros, capas e progresso ficam só neste aparelho.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(14.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text("Licenças de terceiros", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        LICENSES.forEach { (name, license) ->
            Row(Modifier.padding(vertical = 6.dp)) {
                Text(name, style = MaterialTheme.typography.labelLarge, color = c.text, modifier = Modifier.weight(1f))
                Text(license, style = MaterialTheme.typography.bodyMedium, color = c.text2)
            }
        }
    }
}

private val LICENSES = listOf(
    "Voz Faber (Piper; dados de treino CC0)" to "MIT",
    "Voz Santa (Kokoro)" to "Apache 2.0",
    "sherpa-onnx" to "Apache 2.0",
    "onnxruntime" to "MIT",
    "espeak-ng" to "GPL-3.0",
    "Fonte Montserrat" to "SIL OFL 1.1",
    "Fonte Literata" to "SIL OFL 1.1",
    "Ícones Lucide" to "ISC",
    "jsoup" to "MIT",
    "PdfBox-Android" to "Apache 2.0",
)
