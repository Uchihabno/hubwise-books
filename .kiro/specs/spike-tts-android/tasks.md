# Plano de Tarefas: Spike TTS Android (HubWise Books)

Este plano segue `requirements.md` e `design.md` (versão 4). **Nenhuma tarefa foi executada.** A execução só começa depois da aprovação do usuário.

## Regras de execução

- Todo o código e os documentos do app ficam em `android/spike-tts/`. Fora dessa pasta, só se mexe em `.kiro/specs/spike-tts-android/` (a spec).
- Trabalho na branch `spike/tts-android`. Um commit por grupo de tarefas, com mensagem em português, e `git add` apenas dos arquivos do grupo.
- Itens marcados **[a confirmar]** dependem da API real do sherpa-onnx ou de ferramentas. Cada um é resolvido e anotado no `design.md` (seção 14) no momento da tarefa.
- Tarefas marcadas **[rede]** baixam arquivos e só rodam com autorização do usuário no dia da execução.
- Tarefas marcadas **[usuário]** são feitas pelo usuário (Android Studio e aparelho). O agente não instala o SDK por linha de comando.
- Tarefas marcadas **[bloqueante]** devem terminar antes das seguintes.
- Se uma voz não funcionar na versão escolhida, isso vira resultado ("não suportado nesta versão") e não bloqueia a entrega. Se NENHUMA versão 1.x servir, o trabalho para e o problema vai ao usuário (design, seção 3.1).

## Grupo 1: Decisão da versão do sherpa-onnx [bloqueante]

- [x] 1. Escolher e fixar a versão do sherpa-onnx **[rede]**. **Resultado: v1.13.8** (design, seção 3.5)
  - [x] 1.1 Listar as releases 1.x e identificar a última que ainda usa `espeak-ng-data`. Resultado: v1.13.8, de 2026-09-10. A v2.0.0 é de 2026-10-23.
  - [x] 1.2 Conferir no código da tag os campos `dataDir` e `lang`, o construtor que carrega de arquivos e a geração com callback. Tudo presente. O callback retorna 1 para continuar e 0 para parar.
  - [x] 1.3 Conferir os artefatos Android. Existe `sherpa-onnx-1.13.8.aar` (50,1 MB, com SHA-256). O módulo do AAR inclui `Tts.kt`. A confirmação final fica para a tarefa 3.1, ao abrir o AAR baixado.
  - [x] 1.4 Conferir os 4 pacotes de modelo: nomes, tamanhos, SHA-256, arquivos (pelo espelho no Hugging Face), `model.int8.onnx` e `sid = 44`. A conferência dos arquivos reais fica para a tarefa 3.2.
  - [x] 1.5 Atualizar o `design.md` (seções 3.1, 3.5 e 14).
  - Requisitos: 1.4, 6.3, 6.13, 9.8

## Grupo 2: Esqueleto do projeto

- [x] 2. Criar o projeto Gradle em `android/spike-tts/`
  - [x] 2.1 Versões fixas: AGP 8.7.3, Gradle 8.11.1, Kotlin 2.0.21 (iguais às do app principal), Compose BOM 2024.12.01, compileSdk e targetSdk 35. A tabela oficial mostra que o Android Studio Rabbit 2 (2026.2.2) aceita AGP de 7.1 a 9.5, então não há atualização obrigatória. O wrapper não tem `distributionSha256Sum`, porque não foi possível ler o checksum oficial.
  - [x] 2.2 `app/build.gradle.kts`: `com.hubwise.books.spiketts`, `minSdk 26`, `abiFilters arm64-v8a`, Compose, e o AAR local `libs/sherpa-onnx-1.13.8.aar`. O AAR foi compilado com Kotlin 1.7.20, que o Kotlin 2.0.21 lê.
  - [x] 2.3 `AndroidManifest.xml` sem `INTERNET`.
  - [x] 2.4 `.gitignore` do spike.
  - [x] 2.5 `git check-ignore` confirmou: `app/libs/*.aar`, `modelos/`, `*.tar.bz2` e `local.properties` ignorados.
  - Requisitos: 1.1 a 1.4, 1.6, 6.1, 6.2, 10.1 a 10.3

## Grupo 3: Scripts de download (PowerShell)

- [ ] 3. Escrever os scripts em `android/spike-tts/scripts/` (commit `90d6740`)
  - [x] 3.1 `baixar-sherpa-onnx.ps1`: rodado. O AAR (50.129.134 bytes) está em `app/libs/`, e o SHA-256 confere (também conferido pelo usuário). O AAR traz `classes.jar` e as bibliotecas nativas `arm64-v8a` (`libsherpa-onnx-jni.so`, `libonnxruntime.so`, `libsherpa-onnx-c-api.so`, `libsherpa-onnx-cxx-api.so`). As classes dentro do `classes.jar` e o manifesto do AAR não foram abertos.
  - [x] 3.2 `baixar-modelos.ps1`: escrito, com tamanho e SHA-256 fixos dos 4 pacotes. **Não rodado** (~590 MB, aguarda autorização do usuário).
  - [x] 3.3 Parâmetro `-Modelo` (`todos`, `piper-faber`, `piper-cadu`, `kokoro`, `kokoro-int8`).
  - [ ] 3.4 Idempotência: conferida só no `baixar-sherpa-onnx.ps1`, onde a segunda execução não baixou de novo. Falta o `baixar-modelos.ps1`.
  - Requisitos: 6.6 a 6.9, 6.12 a 6.14

## Grupo 4: Lógica pura e testes unitários (sem sherpa-onnx)

- [x] 4. Dicionário de pronúncia
  - [x] 4.1 `PronunciationDictionary`: uma regex, mais longa primeiro, `IGNORE_CASE`, substituição por lambda.
  - [x] 4.2 `PronunciationDictionaryTest`: casos da tabela do design, mais um teste de que o resultado não é reprocessado.
  - Requisitos: 5.1 a 5.9

- [x] 5. Métricas e estatísticas
  - [x] 5.1 `RunMetrics`: duração, RTF, `linhaLog()` com `Locale.US` e `linhaErro()`.
  - [x] 5.2 `RunStats`: média e pior RTF, maior `mem_pico_mb` e média de `primeiro_audio_ms` das execuções 2 a 4. A linha `RESUMO` também traz `medidas` e `mem_mb` (acréscimo ao design, para facilitar a planilha).
  - [x] 5.3 `RunMetricsTest` e `RunStatsTest`.
  - Requisitos: 3.1 a 3.12, 3.14, 3.16

- [x] 6. Catálogo de vozes e localizador de modelos
  - [x] 6.1 `Voice` e `Vozes`: as 4 vozes, `sid = 44` e `lang = "pt-br"` nos dois Kokoro.
  - [x] 6.2 `ModelLocator`: pasta `getExternalFilesDir/modelos`, criação, arquivos faltantes e mensagem com o caminho esperado.
  - [x] 6.3 `ModelLocatorTest` com `TemporaryFolder`.
  - [x] 6.4 Parágrafo em `TextoExemplo.kt` e `TextoExemploTest`. **Desvio do design:** o texto ficou numa constante Kotlin, e não em `strings.xml`, para que o teste rode na JVM sem Robolectric.
  - Requisitos: 2.2 a 2.4, 6.3 a 6.5, 6.10, 6.11

- [ ] 7. Ponto de controle dos testes
  - [ ] 7.1 Garantir que os testes unitários do grupo 4 compilam e passam. A execução é feita pelo usuário (tarefa 14), ou pelo agente se o ambiente tiver JDK e SDK. Não afirmar que passaram sem rodar. **Pendente:** esta máquina não tem JDK utilizável nem Gradle, então os testes foram escritos, mas não rodados.

## Grupo 5: Integração com o sherpa-onnx e áudio

- [x] 8. `TtsEngine`, único arquivo que usa a API do sherpa-onnx
  - [x] 8.1 `carregar(voz, pasta, threads)`: configuração VITS ou Kokoro com `dataDir` apontando para `espeak-ng-data`, `lang = "pt-br"` no Kokoro e `numThreads`. Devolve tempo de carga, taxa de amostragem e número de falantes, e recusa `sid` fora do intervalo.
  - [x] 8.2 `gerar(texto, speakerId)`: velocidade 1.0, sempre com `generateWithCallback` (a API da v1.13.8 tem callback). O callback é uma **classe explícita**, e não um lambda, porque o código nativo procura `invoke([F)Ljava/lang/Integer;` e o Kotlin 2.x gera lambdas via invokedynamic. **[a confirmar no aparelho]** O callback registra o primeiro trecho e acumula cópias, que só são usadas se o retorno vier incompleto.
  - [x] 8.3 `liberar()`.
  - [x] 8.4 `UnsatisfiedLinkError` e `IllegalArgumentException` viram `TtsException` com mensagem legível. O registro no Logcat fica no ViewModel (tarefa 10.4).
  - Requisitos: 3.3, 3.5, 3.14, 3.15, 3.16, 4.1, 4.2

- [x] 9. Memória e reprodução
  - [x] 9.1 `MemorySampler`: `Debug.getMemoryInfo`, PSS total em MB, a cada 100 ms em `Dispatchers.Default`, com leitura antes e depois da geração. **[a confirmar custo no aparelho]**
  - [x] 9.2 `AudioPlayer`: `AudioTrack` mono, `ENCODING_PCM_FLOAT`, só depois da geração. **Desvio do design:** usa `MODE_STREAM` em vez de `MODE_STATIC`, para evitar um buffer estático de mais de 3 MB com áudio de cerca de 40 s (o design já previa essa troca). A espera do fim da reprodução tem limite de 3 s.
  - Requisitos: 3.5, 3.13

## Grupo 6: ViewModel e tela

- [x] 10. `SpikeViewModel`
  - [x] 10.1 `StateFlow<SpikeUiState>` com voz, threads (padrão 1), texto, caminho da pasta, fase, erro, taxa de amostragem, última execução, lista de execuções e `RunStats`.
  - [x] 10.2 Fluxo do design (seção 9), com `t0` no toque, log `texto_efetivo` (até 200 caracteres), uma linha `carga ...` a cada carga e `RESUMO` na execução 4.
  - [x] 10.3 `Mutex` em toda operação no motor nativo. Trocar voz ou threads libera o modelo e zera o contador. Os seletores ficam desabilitados durante o processamento. Em `onCleared`, o modelo é liberado depois que a geração em andamento soltar o `Mutex`, porque a chamada nativa não pode ser interrompida.
  - [x] 10.4 Exceções viram `erro` na tela e `Log.e` com a linha `voz=... threads=... erro="..."`, sem fechar o app.
  - Requisitos: 2.7 a 2.10, 3.6 a 3.11, 4.3, 5.6, 5.7

- [x] 11. `SpikeScreen` e `MainActivity`
  - [x] 11.1 Tela única: caminho da pasta (selecionável para copiar), seletor de voz, threads 1/2/4 com `RadioButton`, campo de texto e botão "Gerar e tocar". **Desvio do design:** o seletor de voz usa `OutlinedButton` com `DropdownMenu` (API estável), e não `ExposedDropdownMenuBox` (API experimental), para reduzir o risco de erro de compilação, já que o build não pôde ser testado aqui.
  - [x] 11.2 Painel da última execução, painel da combinação (média e pior caso das execuções 2 a 4) e lista de execuções, com a 1 marcada como aquecimento e as de 5 em diante como "extra".
  - [x] 11.3 Botão e seletores desabilitados durante o processamento, barra de progresso e erros em vermelho, com o caminho esperado quando falta modelo. Usa `safeDrawingPadding`, porque o targetSdk 35 força o modo edge-to-edge no Android 15.
  - Requisitos: 2.1 a 2.10, 3.1, 6.4, 6.10

## Grupo 7: Documentos de entrega

- [x] 12. Escrever os documentos em português do Brasil. Feito: `README.md`, `RESULTADOS.md` (com os tamanhos dos modelos medidos pelo usuário e as células de medição vazias) e `LICENCAS.md` (licenças lidas nas fontes; o onnxruntime ficou "não confirmado" por erro 404; o risco da base lessac foi acrescentado)
  - [ ] 12.1 `RESULTADOS.md`: seção de aparelhos, tabela de desempenho com as **12 linhas** por aparelho (4 vozes × 1, 2 e 4 threads), tabela de tamanhos (cada modelo em MB, taxa de amostragem em Hz, APK sem modelos), notas de método (1 aquecimento, 3 medidas, média e pior caso, velocidade 1.0) e "Conclusão e recomendação" em branco. As células de medição ficam vazias. Link para `LICENCAS.md`.
  - [ ] 12.2 `LICENCAS.md`: tabela por componente (sherpa-onnx, onnxruntime, espeak-ng, espeak-ng-data, Piper faber, Piper cadu, Kokoro multilíngue v1.0 com `pm_santa`, Kokoro int8), com versão, licença, origem, se vai no APK e status. Consultar as licenças na fonte (arquivos `LICENSE` dos pacotes baixados, repositórios, cartões dos modelos). O que não for confirmado fica "não confirmado". Incluir a seção **"Risco R1: espeak-ng (GPL-3.0)"** (design 3.3) e o aviso de que não é aconselhamento jurídico. **[rede]**
  - [ ] 12.3 `README.md` para iniciante, com as 12 seções do design (11), incluindo: pré-requisitos, abrir `android/spike-tts/` no Android Studio, scripts de download, USB e depuração, instalar e abrir uma vez, copiar os modelos pelo **Device Explorer** (passos numerados) e por `adb push` (com `adb shell ls`), os avisos do Android 11+ e da desinstalação, roteiro de medição (1 aquecimento + 3 medidas, média e pior caso, 12 combinações), leitura do Logcat com `tag:SpikeTTS`, explicação de RTF, `mem_mb`, `mem_pico_mb`, `primeiro_audio_ms`, `sr_hz`, medição de tamanhos e problemas comuns. Avisar que emulador x86 não serve para medir.
  - Requisitos: 7.1 a 7.13, 8.1 a 8.9, 9.1 a 9.9

## Grupo 8: Verificação e entrega

- [ ] 13. Revisão de consistência (agente)
  - [ ] 13.1 Conferir cada requisito contra os arquivos criados, com a tabela de rastreabilidade (abaixo).
  - [ ] 13.2 Conferir que o manifesto não tem `INTERNET`, que nenhum modelo ou biblioteca baixada está no Git, e que nada fora de `android/spike-tts/` e `.kiro/specs/spike-tts-android/` mudou (`git diff --stat` contra `main`).
  - [ ] 13.3 Conferir que `RESULTADOS.md` não tem números inventados.

- [ ] 14. Build e testes **[usuário]**
  - [ ] 14.1 O usuário abre `android/spike-tts/` no Android Studio, aceita as instalações do SDK pedidas e espera o Gradle Sync.
  - [ ] 14.2 O usuário roda os testes unitários e "Build > Build APK(s)", e envia ao agente o resultado (sucesso, ou a mensagem de erro).
  - [ ] 14.3 O agente corrige os erros recebidos. Repetir até o build passar. O relatório de entrega registra o resultado informado, com as versões das ferramentas.
  - Requisitos: 1.5, 10.6

- [ ] 15. Medição em aparelho **[usuário]**
  - [ ] 15.1 Instalar no celular `arm64-v8a`, copiar os modelos e rodar as 12 combinações (1 aquecimento + 3 medidas cada), conforme o README.
  - [ ] 15.2 Preencher `RESULTADOS.md` (inclui média, pior caso, memória, primeiro áudio, taxa de amostragem, tamanho dos modelos e do APK sem modelos).
  - [ ] 15.3 Ouvir as 4 vozes e anotar nas observações a qualidade, a pronúncia do dicionário e, no caso do int8, a comparação com o Kokoro normal (risco R4).
  - Requisitos: 3, 4, 8

- [ ] 16. Fechamento
  - [ ] 16.1 Relatório de entrega curto: o que foi feito, versão do sherpa-onnx escolhida e o motivo, itens "a confirmar" resolvidos, resultado do build informado pelo usuário, riscos abertos (R1 e R4) e o que ficou sem verificar.
  - [ ] 16.2 Commit final e push na branch `spike/tts-android`.

## Ordem sugerida e dependências

```
1 (versão) ──► 2 (projeto) ──► 3 (scripts)
                  │
                  ├──► 4, 5, 6 (lógica pura) ──► 7 (controle)
                  │
1 ───────────────► 8 (TtsEngine) ──► 9 ──► 10 ──► 11
                                                   │
12 (documentos) ◄── depende de 1, 3 e dos nomes finais ──┘
13 ──► 14 (usuário) ──► 15 (usuário) ──► 16
```

As tarefas 4, 5 e 6 não dependem da API do sherpa-onnx e podem ser feitas em paralelo com a 1. A tarefa 6.1 usa os nomes de arquivo da 1.4.

## Rastreabilidade (requisito → tarefa)

| Requisito | Tarefas |
|-----------|---------|
| 1. Projeto Android | 1, 2, 14 |
| 2. Tela de teste | 6, 10, 11 |
| 3. Medição e registro | 5, 8, 9, 10, 11 |
| 4. 1, 2 e 4 threads | 8, 10, 11, 15 |
| 5. Dicionário de pronúncia | 4, 10 |
| 6. Modelos fora do Git e do APK | 2, 3, 6, 12 |
| 7. README | 12.3 |
| 8. RESULTADOS.md | 12.1, 15 |
| 9. LICENCAS.md | 1, 12.2 |
| 10. Qualidade e entrega | 2, 7, 13, 14, 16 |

## Riscos que podem parar o trabalho

| Risco | Tarefa que o revela | Ação |
|-------|---------------------|------|
| Nenhuma versão 1.x do sherpa-onnx carrega as vozes em pt-BR com espeak-ng | 1 | Parar e avisar o usuário. Não mudar para a 2.x sem decisão dele. |
| A biblioteca da versão 1.x não vem como AAR | 1.3 | Usar `jniLibs` mais o Kotlin da mesma tag, e registrar a licença. |
| Falta de memória ao carregar o Kokoro no aparelho | 15 | Registrar no RESULTADOS.md. É um resultado, e justifica a variante int8 (R4). |
| O callback distorce o RTF | 8.2 e 15 | Aplicar a regra do design 8.1 (limiar de 5%). |
| Gradle Sync falha sem `gradle-wrapper.jar` | 14 | Gerar o wrapper com `gradle wrapper` no Android Studio e commitar os arquivos. |
