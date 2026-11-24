package com.hubwise.books.spiketts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private val OPCOES_THREADS = listOf(1, 2, 4)

/** Tela única do spike (Requisito 2). Sem design próprio: componentes padrão do Material 3. */
@Composable
fun SpikeScreen(viewModel: SpikeViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    SpikeConteudo(
        s = estado,
        aoEscolherVoz = viewModel::selecionarVoz,
        aoEscolherThreads = viewModel::selecionarThreads,
        aoMudarTexto = viewModel::alterarTexto,
        aoGerar = viewModel::gerarETocar,
    )
}

@Composable
private fun SpikeConteudo(
    s: SpikeUiState,
    aoEscolherVoz: (Voice) -> Unit,
    aoEscolherThreads: (Int) -> Unit,
    aoMudarTexto: (String) -> Unit,
    aoGerar: () -> Unit,
) {
    val livre = !s.ocupado
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Spike TTS", style = MaterialTheme.typography.headlineSmall)

        Column {
            Text("Pasta dos modelos:", style = MaterialTheme.typography.labelMedium)
            SelectionContainer {
                Text(
                    s.caminhoModelos.ifEmpty { "(indisponível)" },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        SeletorVoz(s.vozes, s.voz, livre, aoEscolherVoz)
        SeletorThreads(s.threads, livre, aoEscolherThreads)

        OutlinedTextField(
            value = s.texto,
            onValueChange = aoMudarTexto,
            enabled = livre,
            label = { Text("Texto (${s.texto.length} caracteres)") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp),
        )

        Button(onClick = aoGerar, enabled = livre, modifier = Modifier.fillMaxWidth()) {
            Text("Gerar e tocar")
        }

        Text("Fase: ${rotuloFase(s.fase)}")
        if (s.ocupado) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        s.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        s.ultima?.let { PainelUltima(it) }
        s.stats?.let { PainelCombinacao(it) }
        if (s.execucoes.isNotEmpty()) ListaExecucoes(s.execucoes)
    }
}

@Composable
private fun SeletorVoz(vozes: List<Voice>, atual: Voice, habilitado: Boolean, aoEscolher: (Voice) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { aberto = true }, enabled = habilitado) {
            Text("Voz: ${atual.rotulo}")
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            vozes.forEach { voz ->
                DropdownMenuItem(
                    text = { Text(voz.rotulo) },
                    onClick = {
                        aberto = false
                        aoEscolher(voz)
                    },
                )
            }
        }
    }
}

@Composable
private fun SeletorThreads(atual: Int, habilitado: Boolean, aoEscolher: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Threads:")
        OPCOES_THREADS.forEach { n ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .selectable(selected = atual == n, enabled = habilitado, onClick = { aoEscolher(n) })
                    .padding(horizontal = 8.dp),
            ) {
                RadioButton(selected = atual == n, onClick = null, enabled = habilitado)
                Text("$n")
            }
        }
    }
}

@Composable
private fun PainelUltima(m: RunMetrics) {
    Column {
        val titulo = "Última execução: ${m.exec}" + sufixoExec(m.exec)
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        Text("Carga: " + (m.cargaNs?.let { segundos(it) } ?: "reutilizado"))
        Text("Geração: ${segundos(m.geracaoNs)}   Áudio: ${decimal(m.audioSegundos)} s")
        Text("RTF: ${decimal(m.rtf)}")
        Text("Memória: ${m.memMb} MB após a carga, pico de ${m.memPicoMb} MB")
        Text("Primeiro áudio: " + (m.primeiroAudioMs?.let { "$it ms" } ?: "não suportado"))
        Text("Taxa de amostragem: ${m.taxaAmostragemHz} Hz")
    }
}

@Composable
private fun PainelCombinacao(st: RunStats) {
    Column {
        Text(
            "Combinação atual (execuções 2 a 4): ${st.medidas} de ${RunStats.TOTAL_MEDIDAS}",
            style = MaterialTheme.typography.titleSmall,
        )
        Text("RTF médio: ${decimal(st.rtfMedio)}   Pior caso: ${decimal(st.rtfPior)}")
        Text("Memória: ${st.memMb} MB após a carga, pico de ${st.memPicoMb} MB")
        Text("Primeiro áudio médio: " + (st.primeiroAudioMsMedio?.let { "$it ms" } ?: "não suportado"))
    }
}

@Composable
private fun ListaExecucoes(execucoes: List<RunMetrics>) {
    Column {
        Text("Execuções", style = MaterialTheme.typography.titleSmall)
        execucoes.forEach { m ->
            Text(
                "${m.exec}${sufixoExec(m.exec)}: RTF ${decimal(m.rtf)}, geração ${segundos(m.geracaoNs)}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun sufixoExec(exec: Int): String = when {
    exec == RunMetrics.EXEC_AQUECIMENTO -> " (aquecimento)"
    exec > RunStats.ULTIMA_MEDIDA -> " (extra)"
    else -> ""
}

private fun rotuloFase(fase: Fase): String = when (fase) {
    Fase.PARADO -> "parado"
    Fase.CARREGANDO -> "carregando o modelo…"
    Fase.GERANDO -> "gerando o áudio…"
    Fase.TOCANDO -> "tocando…"
}

private fun decimal(valor: Double): String = String.format(Locale.getDefault(), "%.2f", valor)

private fun segundos(ns: Long): String = decimal(ns / 1_000_000_000.0) + " s"
