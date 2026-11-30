package com.hubwise.books.ui.profile

import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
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
fun AboutScreen(onBack: () -> Unit, onOpenLicense: (Int) -> Unit = {}) {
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
            "A voz é gerada no seu celular, sem internet. O app não envia seus livros para nenhum servidor e não coleta dados. " +
                "Se o backup do Google estiver ligado no celular, a biblioteca, o progresso, as preferências e o dicionário entram nele " +
                "(os textos dos livros, as capas e a voz, não). " +
                "Política de privacidade: hubwise.app.br/privacidade",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(14.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text("Licenças de terceiros", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        THIRD_PARTY.forEachIndexed { i, tp ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Ler a licença") { onOpenLicense(i) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tp.name, style = MaterialTheme.typography.labelLarge, color = c.text, modifier = Modifier.weight(1f))
                Text(tp.license, style = MaterialTheme.typography.bodyMedium, color = c.text2)
            }
        }
    }
}

/** A8 · componentes de terceiros que vão dentro do app, com o aviso e o texto completo da licença (assets/licencas) */
data class ThirdParty(val name: String, val license: String, val notice: String, val file: String)

val THIRD_PARTY = listOf(
    ThirdParty("sherpa-onnx (motor de voz)", "Apache 2.0", "Copyright (c) Xiaomi Corporation e colaboradores do projeto k2-fsa", "apache-2.0.txt"),
    ThirdParty(
        "onnxruntime",
        "MIT",
        "Copyright (c) Microsoft Corporation. Inclui componentes de terceiros listados em github.com/microsoft/onnxruntime (ThirdPartyNotices.txt)",
        "mit.txt",
    ),
    ThirdParty("piper-phonemize (dentro do sherpa-onnx)", "MIT", "Copyright (c) Michael Hansen", "mit.txt"),
    ThirdParty(
        "espeak-ng (pronúncia)",
        "GPL-3.0",
        "Copyright (C) Jonathan Duddington, Reece H. Dunn e colaboradores. Código-fonte da versão usada (com os dados espeak-ng-data): " +
            "github.com/csukuangfj/espeak-ng, commit ed530aa, compilado pelo sherpa-onnx 1.13.8",
        "gpl-3.0.txt",
    ),
    ThirdParty("Voz Faber (Piper pt_BR faber)", "MIT", "Modelo Piper (rhasspy/piper-voices); dados de treino CC0 (NabuCasa voice-datasets)", "mit.txt"),
    ThirdParty("Jetpack Compose, AndroidX, Media3, Room, WorkManager", "Apache 2.0", "Copyright (c) The Android Open Source Project", "apache-2.0.txt"),
    ThirdParty("Kotlin e kotlinx.coroutines", "Apache 2.0", "Copyright (c) JetBrains s.r.o. e colaboradores", "apache-2.0.txt"),
    ThirdParty("jsoup (leitura de EPUB)", "MIT", "Copyright (c) Jonathan Hedley", "mit.txt"),
    ThirdParty(
        "PdfBox-Android (leitura de PDF)",
        "Apache 2.0",
        "Copyright (c) The Apache Software Foundation e Tom Roush. Este produto inclui software desenvolvido pela Apache Software Foundation (apache.org)",
        "apache-2.0.txt",
    ),
    ThirdParty(
        "Recursos do PdfBox: fonte Liberation Sans e métricas Adobe Core14",
        "SIL OFL 1.1 / Adobe",
        "Liberation Sans: Copyright (c) Red Hat, Inc. (SIL OFL 1.1). Arquivos AFM Core14 e glyphlist: Copyright (c) Adobe Systems Incorporated, " +
            "distribuídos com permissão de reprodução e uso desde que este aviso seja mantido",
        "ofl-generica.txt",
    ),
    ThirdParty("Guava (usado pelo Media3)", "Apache 2.0", "Copyright (c) The Guava Authors", "apache-2.0.txt"),
    ThirdParty("Ícones Lucide", "ISC", "Copyright (c) Lucide Contributors; partes Copyright (c) Cole Bemis (Feather, MIT)", "isc.txt"),
    ThirdParty("Fonte Montserrat", "SIL OFL 1.1", "Copyright The Montserrat Project Authors", "ofl-montserrat.txt"),
    ThirdParty("Fonte Literata", "SIL OFL 1.1", "Copyright The Literata Project Authors", "ofl-literata.txt"),
)

/** A8 · texto completo de uma licença (lido dos assets fora da thread principal) */
@Composable
fun LicenseScreen(index: Int, onBack: () -> Unit) {
    val c = HubWiseTheme.colors
    val tp = THIRD_PARTY.getOrNull(index)
    if (tp == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    val context = LocalContext.current
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(tp.file) {
        text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { context.assets.open("licencas/${tp.file}").bufferedReader().use { it.readText() } }.getOrNull()
        }
    }
    SubPage(tp.name, onBack) {
        Text("${tp.license} · ${tp.notice}", style = MaterialTheme.typography.bodyMedium, color = c.text2)
        Spacer(Modifier.height(16.dp))
        Text(text ?: "Carregando…", style = MaterialTheme.typography.bodySmall, color = c.text)
    }
}
