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

- [ ] 1. Escolher e fixar a versão do sherpa-onnx **[rede]**
  - [ ] 1.1 Listar as releases 1.x e identificar a última que ainda usa `espeak-ng-data`. Registrar a tag e a data.
  - [ ] 1.2 No código da tag escolhida, conferir os campos `dataDir` e `lang` do VITS/Piper e do Kokoro, o construtor que carrega de arquivos e a existência de geração com callback (e o significado do retorno do callback). **[a confirmar]**
  - [ ] 1.3 Conferir quais artefatos Android a tag publica (AAR ou pacote `jniLibs`), seus nomes, tamanhos e se há hash. Conferir se o AAR traz as classes Kotlin. **[a confirmar]**
  - [ ] 1.4 Conferir, no release `tts-models`, os arquivos dos 4 pacotes (`vits-piper-pt_BR-faber-medium`, `vits-piper-pt_BR-cadu-medium`, `kokoro-multi-lang-v1_0`, `kokoro-int8-multi-lang-v1_0`): nomes exatos, tamanhos, presença de `espeak-ng-data`, nome do arquivo do modelo int8 e o speaker ID de `pm_santa` (44, esperado). **[a confirmar]**
  - [ ] 1.5 Atualizar o `design.md` (seções 3.4, 6.3, 7 e 14) com a versão escolhida, os motivos, os links e os itens resolvidos. Se nenhuma 1.x servir, PARAR e avisar o usuário.
  - Requisitos: 1.4, 6.3, 6.13, 9.8

## Grupo 2: Esqueleto do projeto

- [ ] 2. Criar o projeto Gradle em `android/spike-tts/`
  - [ ] 2.1 Criar `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` e `gradle/wrapper/gradle-wrapper.properties`, com versões fixadas (AGP, Gradle, Kotlin, Compose BOM, compileSdk). Escolher as versões compatíveis com o Android Studio do usuário. **[a confirmar]**
  - [ ] 2.2 Criar `app/build.gradle.kts` com `namespace` e `applicationId` `com.hubwise.books.spiketts`, `minSdk 26`, `abiFilters arm64-v8a`, Compose habilitado e a dependência da biblioteca sherpa-onnx conforme a tarefa 1.3.
  - [ ] 2.3 Criar `app/src/main/AndroidManifest.xml` sem a permissão `INTERNET` e com a `MainActivity`.
  - [ ] 2.4 Criar `android/spike-tts/.gitignore`: `*.onnx`, `*.bin`, `*.tar.bz2`, `modelos/`, `app/libs/`, `build/`, `.gradle/`, `*.apk`, `local.properties`, `.idea/`, e a pasta de `jniLibs` baixada, se houver.
  - [ ] 2.5 Verificar com `git status` e `git check-ignore` que modelos e bibliotecas baixadas ficam ignorados.
  - Requisitos: 1.1 a 1.4, 1.6, 6.1, 6.2, 10.1 a 10.3

## Grupo 3: Scripts de download (PowerShell)

- [ ] 3. Escrever os scripts em `android/spike-tts/scripts/`
  - [ ] 3.1 `baixar-sherpa-onnx.ps1`: baixa a biblioteca Android da versão fixada para o local ignorado pelo Git. Idempotente, com validação de tamanho e `.part` renomeado só no fim. **[rede, a confirmar]**
  - [ ] 3.2 `baixar-modelos.ps1`: baixa os 4 pacotes do release `tts-models`, extrai com `tar`, renomeia as pastas para `piper-faber`, `piper-cadu`, `kokoro-multi-lang-v1_0` e `kokoro-int8-multi-lang-v1_0` dentro de `modelos/`, confere os arquivos obrigatórios, informa falhas com clareza e imprime o tamanho de cada modelo em MB. **[rede, a confirmar]**
  - [ ] 3.3 Parâmetro opcional para baixar só um modelo (útil para testes).
  - [ ] 3.4 Rodar os scripts duas vezes e conferir a idempotência. **[rede]**
  - Requisitos: 6.6 a 6.9, 6.12 a 6.14

## Grupo 4: Lógica pura e testes unitários (sem sherpa-onnx)

- [ ] 4. Dicionário de pronúncia
  - [ ] 4.1 Implementar `PronunciationDictionary` (design 8.2): uma regex, mais longa primeiro, `IGNORE_CASE`, substituição por lambda.
  - [ ] 4.2 Escrever `PronunciationDictionaryTest` com os casos da tabela do design (inclui variações de caixa e texto vazio).
  - Requisitos: 5.1 a 5.9

- [ ] 5. Métricas e estatísticas
  - [ ] 5.1 Implementar `RunMetrics`: duração (amostras ÷ taxa), RTF e formatação da linha de log com `Locale.US` (inclui `carga_ms=reutilizado`, `primeiro_audio_ms=nao_suportado`, `mem_mb`, `mem_pico_mb`, `sr_hz`, `erro`).
  - [ ] 5.2 Implementar `RunStats`: média e pior RTF, média de `primeiro_audio_ms` e maior `mem_pico_mb` das execuções 2 a 4. Execução 1 e execuções a partir da 5 não entram.
  - [ ] 5.3 Escrever `RunMetricsTest` e `RunStatsTest` (taxas 22050 e 24000, formatação exata da linha, exclusão do aquecimento).
  - Requisitos: 3.1 a 3.12, 3.14, 3.16

- [ ] 6. Catálogo de vozes e localizador de modelos
  - [ ] 6.1 Implementar `Voice` com as 4 vozes, usando os nomes de arquivo obtidos na tarefa 1.4. Speaker ID 44 para os dois Kokoro. **[a confirmar]**
  - [ ] 6.2 Implementar `ModelLocator`: pasta `getExternalFilesDir/modelos`, criação da pasta, lista de arquivos faltantes, caminho esperado na mensagem.
  - [ ] 6.3 Escrever `ModelLocatorTest` com pasta temporária (pasta ausente, arquivo faltando, tudo presente).
  - [ ] 6.4 Colocar o parágrafo de exemplo (586 caracteres, do design) em recurso de string e escrever o teste de tamanho (550 a 650) e de presença de "HubWise Books" e "HubWise".
  - Requisitos: 2.2 a 2.4, 6.3 a 6.5, 6.10, 6.11

- [ ] 7. Ponto de controle dos testes
  - [ ] 7.1 Garantir que os testes unitários do grupo 4 compilam e passam. A execução é feita pelo usuário (tarefa 14), ou pelo agente se o ambiente tiver JDK e SDK. Não afirmar que passaram sem rodar.

## Grupo 5: Integração com o sherpa-onnx e áudio

- [ ] 8. `TtsEngine`, único arquivo que usa a API do sherpa-onnx
  - [ ] 8.1 Implementar `carregar(voz, threads)`: monta a configuração Piper/VITS ou Kokoro com o `dataDir` do espeak-ng e, no Kokoro, `lang = "pt-br"`. Aplica o número de threads e devolve tempo de carga e taxa de amostragem. **[a confirmar]**
  - [ ] 8.2 Implementar `gerar(texto, speakerId)` com velocidade 1.0. Usa geração com callback se existir (registra o instante do primeiro trecho, acumula os trechos, não toca nada no callback). Sem callback, usa a geração simples e devolve `primeiroTrecho = null`. **[a confirmar]**
  - [ ] 8.3 Implementar `liberar()`.
  - [ ] 8.4 Converter exceções da biblioteca em mensagens legíveis, com a causa no Logcat.
  - Requisitos: 3.3, 3.5, 3.14, 3.15, 3.16, 4.1, 4.2

- [ ] 9. Memória e reprodução
  - [ ] 9.1 Implementar `MemorySampler`: `Debug.getMemoryInfo`, PSS total em MB, amostragem a cada 100 ms em `Dispatchers.Default`, com leitura antes e depois da geração. Documentar o intervalo no código. **[a confirmar custo]**
  - [ ] 9.2 Implementar `AudioPlayer` com `AudioTrack` mono `ENCODING_PCM_FLOAT` em `MODE_STATIC`, tocando só depois da geração. **[a confirmar com áudios longos]**
  - Requisitos: 3.5, 3.13

## Grupo 6: ViewModel e tela

- [ ] 10. `SpikeViewModel`
  - [ ] 10.1 Estado (`StateFlow`) com voz, threads, texto, fase, métricas, execuções e `RunStats`.
  - [ ] 10.2 Fluxo de geração do design (seção 9): `t0`, verificação do modelo, dicionário, carga se preciso, `mem_mb`, amostragem, geração, cálculo, log, `RESUMO` na execução 4, reprodução.
  - [ ] 10.3 `Mutex` contra gerações simultâneas. Trocar voz ou threads libera o modelo e zera o contador de execuções. `onCleared` libera o modelo.
  - [ ] 10.4 Erros viram estado `Erro` com mensagem legível e `Log.e`, sem fechar o app.
  - Requisitos: 2.7 a 2.10, 3.6 a 3.11, 4.3, 5.6, 5.7

- [ ] 11. `SpikeScreen` e `MainActivity`
  - [ ] 11.1 Tela única em Compose: caminho da pasta de modelos, seletor com as 4 vozes (a 4ª é "Kokoro pm_santa (int8)"), seletor de threads 1/2/4, campo de texto editável com o parágrafo de exemplo, botão "Gerar e tocar".
  - [ ] 11.2 Painel da última execução (carga, geração, duração do áudio, RTF, memória após carga e pico, primeiro áudio, taxa de amostragem), lista de execuções com a 1 marcada como aquecimento, e média e pior caso da combinação.
  - [ ] 11.3 Botão desabilitado durante o processamento e mensagens de erro visíveis, com o caminho esperado quando faltar modelo.
  - Requisitos: 2.1 a 2.10, 3.1, 6.4, 6.10

## Grupo 7: Documentos de entrega

- [ ] 12. Escrever os documentos em português do Brasil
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
  - [ ] 14.1 O usu��rio abre `android/spike-tts/` no Android Studio, aceita as instalações do SDK pedidas e espera o Gradle Sync.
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
