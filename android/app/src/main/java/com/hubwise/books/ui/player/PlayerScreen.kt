package com.hubwise.books.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.hubwise.books.narration.GenSpeed
import androidx.compose.runtime.setValue

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.Chapter
import com.hubwise.books.domain.ChapterGroup
import com.hubwise.books.domain.chapterGroups
import com.hubwise.books.domain.mainChapterCount
import com.hubwise.books.domain.formatDuration
import com.hubwise.books.domain.formatSpeed
import com.hubwise.books.domain.remainingAtSpeedSec
import com.hubwise.books.narration.NarratorPhase
import com.hubwise.books.narration.NarratorState
import com.hubwise.books.narration.SleepMode
import com.hubwise.books.narration.SleepState
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.EmptyState
import com.hubwise.books.ui.components.IconAction
import com.hubwise.books.ui.components.SheetRow
import com.hubwise.books.ui.narration.SpeedStepper
import com.hubwise.books.ui.narration.VoicePicker
import com.hubwise.books.ui.narration.rememberVoicePreview
import androidx.compose.foundation.layout.BoxWithConstraints
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Player em tela cheia (UX 2.0 · D1), aberto pelo mini player; ⌄ minimiza.
 * Capa grande (ou o texto que a voz lê, D3); barra do capítulo; ◀ capítulo,
 * −15 s, tocar/pausar, +30 s, capítulo ▶; atalhos Capítulos, Texto,
 * Voz e velocidade (D2) e Timer.
 */

private enum class PlayerSheet { CHAPTERS, SPEED, SLEEP }

/** opções do timer (protótipo: SLEEP_OPTIONS) */
private val SLEEP_OPTIONS = listOf(
    Triple("Desligado", SleepMode.OFF, 0),
    Triple("15 minutos", SleepMode.MINUTES, 15),
    Triple("30 minutos", SleepMode.MINUTES, 30),
    Triple("45 minutos", SleepMode.MINUTES, 45),
    Triple("60 minutos", SleepMode.MINUTES, 60),
    Triple("Fim do capítulo", SleepMode.CHAPTER, 0),
)

/** O que a tela mostra, calculado do livro + leitura (sem regra na tela). */
data class PlayerView(
    val chapter: Int,
    val phase: NarratorPhase,
    /** posição no capítulo, de 0 a 1 */
    val fraction: Float,
    /** duração do capítulo na velocidade do livro */
    val chapterSec: Int,
    val status: String,
)

fun playerView(
    b: Book,
    st: NarratorState,
    nowMs: Long = android.os.SystemClock.elapsedRealtime(),
    heard: com.hubwise.books.narration.Narrator.Heard? = null,
): PlayerView {
    val mine = st.bookId == b.id
    val phase = if (mine) st.phase else NarratorPhase.IDLE
    val reading = phase == NarratorPhase.PLAYING || phase == NarratorPhase.PAUSED || phase == NarratorPhase.PREPARING
    val chapter = (if (mine && reading) st.chapterIndex else b.position.chapterIndex).coerceIn(0, (b.chapters.size - 1).coerceAtLeast(0))
    val rawSec = b.chapters.getOrNull(chapter)?.durationSec ?: 0
    val fraction = when {
        // o melhor: o que o alto-falante já tocou de verdade
        mine && heard != null && heard.bookId == b.id && heard.chapter == st.chapterIndex && st.sentences > 0 &&
            (phase == NarratorPhase.PLAYING || phase == NarratorPhase.PAUSED) ->
            (heard.sentence + heard.within) / st.sentences
        // sem leitura do alto-falante ainda: estimativa pelo tempo do trecho
        mine && st.sentences > 0 && (phase == NarratorPhase.PLAYING || phase == NarratorPhase.PAUSED) ->
            ((st.sentence - 1).coerceAtLeast(0) + st.sentenceProgress(nowMs)) / st.sentences
        chapter == b.position.chapterIndex && rawSec > 0 -> b.position.sec.toFloat() / rawSec
        else -> 0f
    }.coerceIn(0f, 1f)
    val status = when (phase) {
        NarratorPhase.PREPARING -> st.message ?: "Preparando a voz…"
        NarratorPhase.PLAYING -> "Lendo · trecho ${st.sentence} de ${st.sentences}"
        NarratorPhase.PAUSED -> st.message ?: "Pausado"
        NarratorPhase.ERROR -> st.message ?: "Não foi possível ler o livro."
        NarratorPhase.IDLE -> st.message.takeIf { mine } ?: when {
            b.completed -> "Livro concluído"
            b.position.sentence > 0 || b.position.sec > 0 -> "Continua de onde você parou"
            else -> "Pronto para ouvir"
        }
    }
    return PlayerView(chapter, phase, fraction, (rawSec / b.speed.coerceAtLeast(0.1f)).toInt(), status)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(vm: AppViewModel, onClose: () -> Unit, onOpenLibrary: () -> Unit, onOpenDetails: (String) -> Unit) {
    val c = HubWiseTheme.colors
    val book by vm.playerBook.collectAsStateWithLifecycle()
    val st by vm.narration.collectAsStateWithLifecycle()
    val sleep by vm.sleep.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val showText = prefs?.playerShowsText == true
    var sheet by rememberSaveable { mutableStateOf<PlayerSheet?>(null) }
    var sizes by rememberSaveable { mutableStateOf(false) }
    // relógio da barra: só corre enquanto lê
    var now by remember { mutableStateOf(android.os.SystemClock.elapsedRealtime()) }
    var heard by remember { mutableStateOf<com.hubwise.books.narration.Narrator.Heard?>(null) }
    LaunchedEffect(st.phase, st.sentence) {
        now = android.os.SystemClock.elapsedRealtime()
        heard = vm.heard()
        while (st.phase == NarratorPhase.PLAYING) {
            delay(250)
            now = android.os.SystemClock.elapsedRealtime()
            heard = vm.heard()
        }
    }
    val b = book
    val coversVer by com.hubwise.books.ui.components.Covers.version.collectAsStateWithLifecycle()
    val hasText = remember(b?.id, coversVer) { b != null && vm.canNarrate(b) }
    val textMode = showText && hasText
    // tela baixa, deitada ou letra grande do sistema: a página rola e o meio tem altura fixa,
    // para os controles nunca ficarem fora da tela
    val compact = LocalConfiguration.current.screenHeightDp < 640 || LocalDensity.current.fontScale > 1.3f
    val middle = if (compact) Modifier.height(340.dp) else Modifier

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 20.dp),
    ) {
        // ---- topo: ⌄ minimiza · o que toca · favorito e detalhes ----
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.ChevronDown, "Minimizar o player", onClose)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "TOCANDO AGORA",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.text3,
                    modifier = Modifier.semantics { heading() },
                )
                if (b != null) {
                    // o capítulo como o livro chama ("22", "Capítulo 3"); a contagem do arquivo fica nos Capítulos
                    val chIdx = playerView(b, st).chapter
                    Text(
                        b.chapters.getOrNull(chIdx)?.fullTitle?.takeIf { it.isNotBlank() } ?: "Capítulo ${chIdx + 1} de ${b.chapters.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // TESTE SANTA: velocidade da geração (acima de 1,0x = a voz gera mais rápido do que fala)
                val gen by GenSpeed.value.collectAsState()
                Text(
                    gen?.let { (x, n) ->
                        "Teste Santa · geração " + String.format(java.util.Locale("pt", "BR"), "%.2f", x) + "x a fala ($n trechos)"
                    } ?: "Teste Santa · toque em Ouvir para medir",
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        gen == null -> c.text3
                        gen!!.first >= 1.1 -> c.success
                        gen!!.first >= 1.0 -> c.warning
                        else -> c.error
                    },
                )
            }
            if (b != null) {
                IconAction(
                    if (b.favorite) AppIcons.HeartFilled else AppIcons.Heart,
                    if (b.favorite) "Remover dos favoritos" else "Favoritar",
                    { vm.toggleFavorite(b.id) },
                    tint = if (b.favorite) c.accent else null,
                )
                IconAction(AppIcons.Info, "Detalhes do livro", { onOpenDetails(b.id) })
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }
        if (b == null) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(AppIcons.Headphones, "Nada tocando agora", "Escolha um livro na Biblioteca para começar a ouvir.") {
                    AppButton("Ir para a Biblioteca", onOpenLibrary, small = true)
                }
            }
            return@Column
        }
        val v = playerView(b, st, now, heard)

        // ---- meio: capa grande, ou o texto que a voz lê (D3) ----
        if (textMode) {
            // cabeçalho compacto: o texto ganha a tela
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BookCover(b.title, b.author, b.cover, bookId = b.id, width = 40.dp, showText = false, decorative = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        b.author,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .toggleable(value = sizes, role = Role.Switch) { sizes = it }
                        .semantics { contentDescription = "Tamanho da letra" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.TextSize, contentDescription = null, tint = if (sizes) c.accent else c.text)
                }
            }
            // trecho atual: o que o alto-falante está tocando; parado, o trecho salvo
            val mine = st.bookId == b.id
            val reading = mine && (v.phase == NarratorPhase.PLAYING || v.phase == NarratorPhase.PAUSED || v.phase == NarratorPhase.PREPARING)
            val current = when {
                reading && st.chapterIndex == v.chapter ->
                    heard?.takeIf { it.bookId == b.id && it.chapter == v.chapter }?.sentence ?: (st.sentence - 1).coerceAtLeast(0)
                // livro ouvido antes do A4b: só tem os segundos; o trecho é estimado pela barra
                v.chapter == b.position.chapterIndex && b.position.sentence == 0 && b.position.sec > 0 -> -1
                v.chapter == b.position.chapterIndex -> b.position.sentence
                else -> -1
            }
            val estimate = if (current < 0 && v.chapter == b.position.chapterIndex && b.position.sec > 0) v.fraction else null
            SyncedText(
                vm, b.id, v.chapter, current, prefs?.textSize ?: 1,
                enabled = v.phase != NarratorPhase.PREPARING,
                estimate = estimate,
                modifier = if (compact) middle else Modifier.weight(1f),
                fill = true,
                showSizes = sizes,
            ) { vm.seekToSentence(b, v.chapter, it) }
        } else {
            BoxWithConstraints((if (compact) middle else Modifier.weight(1f)).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // a capa usa o espaço que sobrar, sem passar de 300 dp nem esmagar o título
                val coverW = minOf(maxWidth * 0.78f, (maxHeight - 76.dp) / 1.5f, 300.dp).coerceAtLeast(96.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BookCover(b.title, b.author, b.cover, bookId = b.id, width = coverW)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        b.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.text,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(b.author, style = MaterialTheme.typography.bodyLarge, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (!hasText) {
            // A8: livro que voltou do backup (celular novo) — o texto fica no arquivo original
            Note(
                if (b.sourceHash != null) {
                    "O texto deste livro não está neste celular. Importe o mesmo arquivo de novo para continuar de onde parou."
                } else {
                    "Este livro não tem texto para ler. Importe um PDF, EPUB ou TXT para ouvir com a voz do app."
                },
            )
            Spacer(Modifier.height(24.dp))
            return@Column
        }
        Spacer(Modifier.height(8.dp))

        // ---- barra de posição do capítulo (vai ao trecho mais próximo: decisão D2 do A5) ----
        var dragging by remember { mutableStateOf<Float?>(null) }
        val shown = dragging ?: v.fraction
        val chapterTitle = b.chapters.getOrNull(v.chapter)?.displayTitle.orEmpty()
        if (!textMode) {
            Text(
                chapterTitle,
                style = MaterialTheme.typography.labelMedium,
                color = c.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { vm.seekToFraction(b, v.chapter, it) }
                dragging = null
            },
            enabled = v.phase != NarratorPhase.PREPARING,
            colors = SliderDefaults.colors(thumbColor = c.text, activeTrackColor = c.primary, inactiveTrackColor = c.surface2),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Posição em $chapterTitle"
                stateDescription = "${formatDuration((v.chapterSec * shown).toInt())} de ${formatDuration(v.chapterSec)}"
            },
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatClock((v.chapterSec * shown).toInt()), style = MaterialTheme.typography.labelSmall, color = c.text2, modifier = Modifier.weight(1f))
            Text(
                if (b.completed) "Livro concluído" else "Faltam ${formatDuration(b.remainingAtSpeedSec)} no livro",
                style = MaterialTheme.typography.labelSmall,
                color = c.text3,
            )
            Text("-" + formatClock((v.chapterSec * (1 - shown)).toInt()), style = MaterialTheme.typography.labelSmall, color = c.text2, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }

        // ---- situação da leitura: o TalkBack anuncia preparo, erro e fim (não cada trecho) ----
        val announce = v.phase == NarratorPhase.PREPARING || v.phase == NarratorPhase.ERROR ||
            (v.phase == NarratorPhase.IDLE && st.bookId == b.id && st.message != null)
        Text(
            v.status,
            style = MaterialTheme.typography.bodyMedium,
            color = if (v.phase == NarratorPhase.ERROR) c.error else c.text2,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).then(if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
        )

        // MEL-01 · livro terminado: o próximo da fila fica à mão (não começa sozinho)
        if (b.completed && v.phase != NarratorPhase.PLAYING) {
            val all by vm.books.collectAsStateWithLifecycle()
            val next = all?.let { com.hubwise.books.domain.nextInQueue(it) }
            if (next != null && next.id != b.id) {
                com.hubwise.books.ui.books.NextInQueueCard(
                    next,
                    com.hubwise.books.domain.queuePosition(all.orEmpty(), next.id),
                    onStart = { vm.startNext(next.id) },
                    Modifier.padding(bottom = 10.dp),
                )
            }
        }

        // ---- controles ----
        val busy = v.phase == NarratorPhase.PREPARING
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconAction(AppIcons.SkipBack, "Capítulo anterior", { vm.playChapter(b, v.chapter - 1) }, enabled = v.chapter > 0 && !busy)
            SkipButton(AppIcons.Rewind, "15", "Voltar 15 segundos", enabled = !busy) { vm.seekBy(b, -15) }
            PlayButton(v.phase, b.completed, onPlay = {
                when (v.phase) {
                    NarratorPhase.PLAYING -> vm.pauseNarration()
                    NarratorPhase.PAUSED -> vm.resumeNarration()
                    NarratorPhase.PREPARING -> Unit
                    else -> if (b.completed) vm.listenAgain(b) else vm.playNarration(b)
                }
            })
            SkipButton(AppIcons.Forward, "30", "Avançar 30 segundos", enabled = !busy) { vm.seekBy(b, 30) }
            IconAction(AppIcons.SkipForward, "Próximo capítulo", { vm.playChapter(b, v.chapter + 1) }, enabled = v.chapter < b.chapters.size - 1 && !busy)
        }
        Spacer(Modifier.height(14.dp))

        // ---- atalhos: Capítulos · Texto · Voz e velocidade · Timer ----
        val sleepLabel = sleepLabel(sleep)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(AppIcons.List, "Capítulos", "Capítulos", modifier = Modifier.weight(1f)) { sheet = PlayerSheet.CHAPTERS }
            Tool(
                AppIcons.TextLines,
                "Texto",
                "Texto do livro",
                on = textMode,
                toggle = true,
                modifier = Modifier.weight(1f),
            ) { vm.setPlayerShowsText(!showText) }
            Tool(AppIcons.Gauge, formatSpeed(b.speed), "Voz e velocidade: ${b.voice.label}, ${formatSpeed(b.speed)}", modifier = Modifier.weight(1f)) {
                sheet = PlayerSheet.SPEED
            }
            Tool(
                AppIcons.Moon,
                sleepLabel ?: "Timer",
                if (sleepLabel == null) "Timer de desligamento" else "Timer de desligamento: $sleepLabel",
                on = sleep.mode != SleepMode.OFF,
                modifier = Modifier.weight(1f),
            ) { sheet = PlayerSheet.SLEEP }
        }
        Spacer(Modifier.height(16.dp))
    }

    val bk = book ?: return
    when (sheet) {
        PlayerSheet.CHAPTERS -> PlayerSheetHost("Capítulos", "${mainChapterCount(bk.chapters)} no total", { sheet = null }) {
            val current = playerView(bk, st).chapter
            // MEL-03: como no sumário do livro — partes como títulos, começo do livro recolhido
            var showFront by remember { mutableStateOf(bk.chapters.getOrNull(current)?.front == true) }
            val rows = remember(bk.chapters, showFront) { chapterRows(bk.chapters, showFront) }
            val list = rememberLazyListState(initialFirstVisibleItemIndex = (rows.indexOfFirst { it.index == current } - 2).coerceAtLeast(0))
            LazyColumn(Modifier.heightIn(max = 480.dp).selectableGroup(), state = list) {
                items(rows.size) { r ->
                    val row = rows[r]
                    val group = row.group
                    when {
                        group != null && group.front -> SheetRow(
                            "Início do livro (${group.indices.size})",
                            { showFront = !showFront },
                            trailing = if (showFront) AppIcons.ChevronUp else AppIcons.ChevronDown,
                        )
                        group != null -> Text(
                            group.label.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accent,
                            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
                        )
                        else -> {
                            val i = row.index
                            SheetRow(
                                bk.chapters[i].displayTitle,
                                {
                                    sheet = null
                                    vm.playChapter(bk, i)
                                },
                                trailing = if (i == current) AppIcons.AudioLines else null,
                                role = Role.RadioButton,
                                selected = i == current,
                            )
                        }
                    }
                }
            }
        }
        PlayerSheet.SPEED -> PlayerSheetHost("Voz e velocidade", "Vale para este livro, na hora.", { sheet = null }) {
            val preview = rememberVoicePreview()
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Voz", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(8.dp))
                VoicePicker(
                    selected = bk.voice,
                    playing = preview.playing,
                    onSelect = {
                        preview.stop() // a voz nova vale para a leitura; a prévia não fica tocando por cima
                        vm.setBookVoice(bk, it)
                    },
                    onPreview = { preview.toggle(it, bk.speed) },
                )
                Spacer(Modifier.height(16.dp))
                Text("Velocidade", style = MaterialTheme.typography.labelLarge, color = c.text2, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(8.dp))
                SpeedStepper(bk.speed) {
                    preview.stop()
                    vm.setBookSpeed(bk, it)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "O padrão dos próximos livros fica no Perfil.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.text3,
                )
            }
        }
        PlayerSheet.SLEEP -> PlayerSheetHost("Timer de desligamento", "A leitura pausa sozinha.", { sheet = null }) {
            Column(Modifier.selectableGroup()) {
                SLEEP_OPTIONS.forEach { (label, mode, min) ->
                    val on = mode == sleep.mode && (mode != SleepMode.MINUTES || min == sleep.chosenMin)
                    SheetRow(
                        label,
                        {
                            vm.setSleep(mode, min)
                            sheet = null
                        },
                        trailing = if (on) AppIcons.Check else null,
                        role = Role.RadioButton,
                        selected = on,
                    )
                }
                if (sleep.mode == SleepMode.MINUTES) {
                    Text(
                        "Pausa em ${formatClock(sleep.remainingSec)}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = HubWiseTheme.colors.text2,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
        }
        null -> Unit
    }
}

/** H5.3: o Player mostra o tempo que falta até pausar ("12:34") */
fun sleepLabel(s: SleepState): String? = when (s.mode) {
    SleepMode.MINUTES -> formatClock(s.remainingSec)
    SleepMode.CHAPTER -> "Fim do cap."
    SleepMode.OFF -> null
}

/** 75 → "1:15"; 3725 → "1:02:05" */
fun formatClock(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSheetHost(title: String, description: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = HubWiseTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() })
            Text(description, style = MaterialTheme.typography.labelSmall, color = c.text2, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            content()
        }
    }
}

@Composable
private fun PlayButton(phase: NarratorPhase, completed: Boolean, onPlay: () -> Unit) {
    val c = HubWiseTheme.colors
    val label = when (phase) {
        NarratorPhase.PLAYING -> "Pausar"
        NarratorPhase.PAUSED -> "Continuar"
        NarratorPhase.PREPARING -> "Preparando a voz"
        else -> if (completed) "Ouvir de novo" else "Ouvir"
    }
    Box(
        Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(c.text) // UX 2.0: botão claro e grande, o foco da tela
            .clickable(enabled = phase != NarratorPhase.PREPARING, role = Role.Button, onClickLabel = label, onClick = onPlay)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (phase == NarratorPhase.PREPARING) {
            CircularProgressIndicator(color = c.bg, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
        } else {
            val icon = when {
                phase == NarratorPhase.PLAYING -> AppIcons.Pause
                completed && phase == NarratorPhase.IDLE -> AppIcons.Restart
                else -> AppIcons.Play
            }
            Icon(icon, contentDescription = null, tint = c.bg, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun SkipButton(icon: androidx.compose.ui.graphics.vector.ImageVector, seconds: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = HubWiseTheme.colors
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) c.text else c.text3, modifier = Modifier.size(34.dp))
        Text(seconds, style = MaterialTheme.typography.labelSmall, color = if (enabled) c.text else c.text3)
    }
}

@Composable
private fun Tool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    caption: String,
    label: String,
    on: Boolean = false,
    /** liga/desliga (TalkBack: "Texto do livro, chave, ligado") */
    toggle: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = HubWiseTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) c.primarySoft else c.surface)
            .then(
                if (toggle) Modifier.toggleable(value = on, role = Role.Switch) { onClick() }
                else Modifier.clickable(role = Role.Button, onClick = onClick),
            )
            .semantics(mergeDescendants = true) { contentDescription = label }
            .heightIn(min = 64.dp)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (on) c.accent else c.text2, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(caption, style = MaterialTheme.typography.labelSmall, color = if (on) c.accent else c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Note(text: String) {
    val c = HubWiseTheme.colors
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = c.text2,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface).padding(14.dp),
    )
}

/** A5 · H4 — mini player acima do menu (protótipo: MiniPlayer.tsx). */
@Composable
fun MiniPlayer(vm: AppViewModel, onOpen: () -> Unit) {
    val c = HubWiseTheme.colors
    val book by vm.playerBook.collectAsStateWithLifecycle()
    val st by vm.narration.collectAsStateWithLifecycle()
    val b = book ?: return
    val v = playerView(b, st)
    val coversVersion by com.hubwise.books.ui.components.Covers.version.collectAsStateWithLifecycle()
    val hasText = remember(b.id, coversVersion) { vm.canNarrate(b) }
    Column(Modifier.fillMaxWidth().background(c.surface2)) {
    MiniProgress(vm, b, st)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClickLabel = "Abrir player", onClick = onOpen)
                .semantics(mergeDescendants = true) { contentDescription = "Abrir player: ${b.title}" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(b.title, b.author, b.cover, bookId = b.id, width = 36.dp, showText = false, decorative = true)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(b.title, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    b.chapters.getOrNull(v.chapter)?.fullTitle.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hasText) {
            val playing = v.phase == NarratorPhase.PLAYING || v.phase == NarratorPhase.PREPARING
            IconAction(
                if (playing) AppIcons.Pause else AppIcons.Play,
                if (playing) "Pausar" else "Tocar",
                {
                    when (v.phase) {
                        NarratorPhase.PLAYING -> vm.pauseNarration()
                        NarratorPhase.PAUSED -> vm.resumeNarration()
                        NarratorPhase.PREPARING -> Unit
                        else -> if (b.completed) vm.listenAgain(b) else vm.playNarration(b)
                    }
                },
                tint = c.accent,
            )
        }
    }
    }
}

/** A7 · H3: barrinha do capítulo no mini player; só ela se redesenha a cada segundo */
@Composable
private fun MiniProgress(vm: AppViewModel, b: Book, st: NarratorState) {
    val c = HubWiseTheme.colors
    var tick by remember { mutableStateOf(0L) }
    val playing = st.bookId == b.id && st.phase == NarratorPhase.PLAYING
    LaunchedEffect(playing) {
        while (playing) {
            delay(1_000)
            tick++
        }
    }
    val fraction = remember(tick, st, b) { playerView(b, st, heard = vm.heard()).fraction }
    Box(Modifier.fillMaxWidth().height(2.dp).background(c.surface3)) {
        Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(c.primary))
    }
}

/** uma linha da lista de capítulos: título de grupo (parte / começo do livro) ou capítulo */
private class ChapterRow(val group: ChapterGroup?, val index: Int)

private fun chapterRows(chapters: List<Chapter>, showFront: Boolean): List<ChapterRow> = buildList {
    for (g in chapterGroups(chapters)) {
        if (g.front || g.label != null) add(ChapterRow(g, -1))
        if (!g.front || showFront) g.indices.forEach { add(ChapterRow(null, it)) }
    }
}
