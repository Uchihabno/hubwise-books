package com.hubwise.books.ui.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.selection.selectableGroup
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
        Spacer(Modifier.height(20.dp))
        // beta6: quanto os botões ⟲ e ⟳ do Player (e do fone) pulam
        val skip = prefs?.skipSec ?: com.hubwise.books.domain.DEFAULT_SKIP
        Text("Voltar e avançar", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.Row(
            Modifier.selectableGroup(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            com.hubwise.books.domain.SKIP_OPTIONS.forEach { sec ->
                com.hubwise.books.ui.components.AppChip(
                    label = "$sec s",
                    selected = sec == skip,
                    onClick = { vm.setSkipSec(sec) },
                    modifier = Modifier.semantics { contentDescription = "Pular $sec segundos" },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Os botões do Player voltam e avançam esse tempo, sempre do começo de uma frase.",
            style = MaterialTheme.typography.labelSmall,
            color = c.text2,
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit, onOpenLicenses: () -> Unit = {}) {
    val c = HubWiseTheme.colors
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    fun open(uri: String) {
        runCatching {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    SubPage("Sobre", onBack) {
        // cartão do app
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(androidx.compose.ui.res.colorResource(com.hubwise.books.R.color.primary_fill)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(com.hubwise.books.R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(108.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("HubWise Books", style = MaterialTheme.typography.titleLarge, color = c.text)
            Text("Versão $version", style = MaterialTheme.typography.labelMedium, color = c.text2)
            if (com.hubwise.books.ui.expired.TestExpiryGate.isTestBuild()) {
                Text(
                    "Versão de teste · válida até ${com.hubwise.books.ui.expired.TestExpiryGate.expiresLabel()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accent,
                )
            }
            Text("Um app da HubWise", style = MaterialTheme.typography.labelMedium, color = c.text3)
            Spacer(Modifier.height(8.dp))
            Text("Conhecimento que acompanha você.", style = MaterialTheme.typography.bodyMedium, color = c.accent)
        }
        Spacer(Modifier.height(20.dp))
        // a história do projeto, contada de um jeito leve
        Text("Como tudo começou", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).padding(16.dp)) {
            STORY.forEachIndexed { i, p ->
                if (i > 0) Spacer(Modifier.height(10.dp))
                Text(p, style = MaterialTheme.typography.bodyMedium, color = if (i == STORY.lastIndex) c.accent else c.text)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Sua privacidade", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        PromiseRow(AppIcons.WifiOff, "A voz é gerada no seu celular, sem internet")
        PromiseRow(AppIcons.Lock, "Seus livros nunca saem do aparelho")
        PromiseRow(AppIcons.ShieldCheck, "Sem anúncios, sem cadastro e sem coleta de dados")
        Spacer(Modifier.height(16.dp))
        AboutLink(AppIcons.FileText, "Política de privacidade", "hubwise.app.br/privacidade") { open("https://hubwise.app.br/privacidade.html") }
        Spacer(Modifier.height(8.dp))
        AboutLink(AppIcons.Mail, "Fale conosco", "suporte@hubwise.app.br") { open("mailto:suporte@hubwise.app.br?subject=HubWise%20Books%20$version") }
        Spacer(Modifier.height(8.dp))
        AboutLink(AppIcons.Scale, "Licenças de código aberto", "Componentes usados no app", onOpenLicenses)
        Spacer(Modifier.height(24.dp))
        Text(
            "Feito com carinho por HubWise Brasil",
            style = MaterialTheme.typography.labelSmall,
            color = c.text3,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private val STORY = listOf(
    "Tudo começou com uma vontade simples: ler mais. 📚",
    "Entre trabalho, família e trânsito, os livros iam se acumulando no celular, esperando um tempo que nunca chegava. " +
        "E quando a solução parecia ser o audiobook, o livro que a gente queria muitas vezes nem existia em áudio.",
    "Daí veio a pergunta: e se qualquer livro pudesse virar áudio, direto no celular, sem depender de ninguém? " +
        "Foi assim que nasceu o HubWise Books, para quem ama aprender e quer levar o conhecimento junto: no carro, na caminhada ou lavando a louça.",
    "O app foi construído passo a passo, ouvindo quem testou cada versão. Muita coisa que está aqui veio de sugestões de quem usou. " +
        "Se você tiver uma ideia, manda pra gente!",
    "Obrigado por fazer parte dessa história. 💜",
)

@Composable
private fun PromiseRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val c = HubWiseTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(c.surface), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.text)
    }
}

@Composable
private fun AboutLink(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = HubWiseTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = c.text)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = c.text3, modifier = Modifier.size(18.dp))
    }
}

/** lista dos componentes de terceiros (obrigatória, mas fora do caminho principal) */
@Composable
fun LicensesScreen(onBack: () -> Unit, onOpenLicense: (Int) -> Unit) {
    val c = HubWiseTheme.colors
    SubPage("Licenças de código aberto", onBack) {
        Text(
            "O HubWise Books é software livre, sob a licença GPL-3.0 ou posterior, e vem sem nenhuma garantia. " +
                "O código-fonte está em $SOURCE_URL. Ele usa estes componentes de código aberto. " +
                "Toque em um para ler a licença completa.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface)) {
            THIRD_PARTY.forEachIndexed { i, tp ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.bg))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Ler a licença") { onOpenLicense(i) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tp.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(tp.license, style = MaterialTheme.typography.labelSmall, color = c.text2)
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = c.text3, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** A8 · componentes de terceiros que vão dentro do app, com o aviso e o texto completo da licença (assets/licencas) */
data class ThirdParty(val name: String, val license: String, val notice: String, val file: String)

/** R1 · o app é distribuído sob a GPL-3.0 (o espeak-ng, GPL, vai dentro dele); o código-fonte fica público aqui */
const val SOURCE_URL = "github.com/Uchihabno/hubwise-books"

val THIRD_PARTY = listOf(
    ThirdParty(
        "HubWise Books (este app)",
        "GPL-3.0 ou posterior",
        "Copyright (C) 2026 Bruno Cardoso de Souza. Você pode redistribuir e modificar o app sob a GPL-3.0 " +
            "ou posterior. Ele é distribuído sem nenhuma garantia. Código-fonte: $SOURCE_URL. " +
            "O nome e a marca HubWise não fazem parte da licença.",
        "gpl-3.0.txt",
    ),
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
