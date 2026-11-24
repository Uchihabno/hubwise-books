# Spike TTS: vozes neurais offline no Android

Este é um app Android mínimo e descartável. Ele mede se as vozes escolhidas para o HubWise Books rodam bem num celular real, **sem internet**. Não é o app do produto: tem uma tela só e nenhum design.

Para cada geração de áudio, o app mostra na tela e grava no Logcat:

| Medida | O que é |
|--------|---------|
| Tempo de carga | Quanto o modelo leva para carregar na memória. |
| Tempo de geração | Quanto leva para transformar o texto em áudio. Não inclui a carga nem a reprodução. |
| Duração do áudio | Quantos segundos de fala foram gerados. |
| **RTF** | Tempo de geração ÷ duração do áudio. Veja a seção 9. |
| Memória | Memória usada pelo app (PSS) logo após a carga e o pico durante a geração. |
| Primeiro áudio | Do toque no botão até a primeira frase de áudio ficar pronta. |
| Taxa de amostragem | Quantas amostras por segundo o modelo gera (Hz). |

Vozes testadas (todas em português do Brasil):

1. **Piper faber** (medium)
2. **Piper cadu** (medium)
3. **Kokoro pm_santa** (Kokoro multilíngue v1.0)
4. **Kokoro pm_santa (int8)**: a mesma voz num modelo reduzido, para ver se mantém a qualidade e ocupa menos memória.

A biblioteca de síntese é o **sherpa-onnx v1.13.8**, a última versão que ainda usa o espeak-ng, com o qual as vozes foram aprovadas. Os motivos e as licenças estão em [LICENCAS.md](LICENCAS.md). Os resultados vão em [RESULTADOS.md](RESULTADOS.md).

---

## 1. O que você precisa

- **Android Studio** (testado com Rabbit 2, 2026.2.2). Ele já traz o JDK.
- No **SDK Manager** do Android Studio (menu **Tools > SDK Manager**): **Android SDK Platform 35** e **Android SDK Build-Tools**. O Android Studio costuma oferecer a instalação sozinho na primeira abertura do projeto.
- **Espaço em disco:** cerca de 1,5 GB no computador (modelos, biblioteca e build) e cerca de 750 MB livres no celular para os 4 modelos.
- **Um celular Android 8.0 ou mais novo com processador de 64 bits (arm64-v8a)**, que é o caso de quase todos os celulares atuais.
- **Um cabo USB** que transmita dados (alguns cabos só carregam).

> **Emulador não serve para medir.** O emulador roda no processador do computador, então os números não dizem nada sobre o celular. Use um aparelho real.

## 2. Baixar a biblioteca e os modelos

Nada disso vai para o Git, porque os arquivos são grandes. Abra o **PowerShell** na pasta raiz do repositório (`hubwise-books`) e rode:

**Biblioteca sherpa-onnx (obrigatória para compilar, cerca de 48 MB):**

```powershell
powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-sherpa-onnx.ps1
```

O script salva `android\spike-tts\app\libs\sherpa-onnx-1.13.8.aar` e confere o tamanho e o SHA-256.

**Modelos de voz (cerca de 590 MB de download):**

```powershell
powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-modelos.ps1
```

O script baixa, confere e extrai os 4 pacotes em `android\spike-tts\modelos\`. Para baixar uma voz só, acrescente `-Modelo piper-faber`, `piper-cadu`, `kokoro` ou `kokoro-int8`.

Os dois scripts podem ser rodados de novo sem problema: o que já estiver baixado e correto não é baixado outra vez.

**Se preferir baixar à mão:** os pacotes estão na página de releases do sherpa-onnx, na versão chamada `tts-models` (https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models):

| Voz | Arquivo | Pasta a criar em `modelos\` |
|-----|---------|-----------------------------|
| Piper faber | `vits-piper-pt_BR-faber-medium.tar.bz2` | `piper-faber` |
| Piper cadu | `vits-piper-pt_BR-cadu-medium.tar.bz2` | `piper-cadu` |
| Kokoro | `kokoro-multi-lang-v1_0.tar.bz2` | `kokoro-multi-lang-v1_0` |
| Kokoro int8 | `kokoro-int8-multi-lang-v1_0.tar.bz2` | `kokoro-int8-multi-lang-v1_0` |

Extraia com `tar -xf nome-do-arquivo.tar.bz2` e renomeie a pasta extraída para o nome da última coluna. O AAR fica em https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.13.8 (`sherpa-onnx-1.13.8.aar`).

Cada pasta de modelo precisa ter o arquivo `.onnx`, o `tokens.txt` e a pasta `espeak-ng-data`. As pastas Kokoro também precisam do `voices.bin`.

## 3. Abrir no Android Studio

1. Abra o Android Studio e escolha **File > Open**.
2. Selecione a pasta **`android\spike-tts`**. Não abra a raiz do repositório: ela contém o protótipo web.
3. Espere o **Gradle Sync** terminar (barra de progresso no rodapé). Na primeira vez ele baixa o Gradle e as bibliotecas, e pode levar alguns minutos.
4. Se aparecer um pedido para instalar componentes do SDK, aceite.

O projeto usa AGP 8.7.3, Gradle 8.11.1 e Kotlin 2.0.21, as mesmas versões do app principal. Se o Android Studio sugerir atualizar o AGP, **não atualize**: a sugestão não é obrigatória.

## 4. Preparar o celular

1. No celular, abra **Configurações > Sobre o telefone** e toque **7 vezes** em **Número da versão** (em alguns aparelhos fica em **Informações do software**). Aparece "Você agora é um desenvolvedor".
2. Volte e abra **Configurações > Sistema > Opções do desenvolvedor** (o caminho muda um pouco entre marcas).
3. Ative **Depuração USB**.
4. Ligue o celular ao computador pelo cabo. Se o celular perguntar o tipo de conexão USB, escolha **Transferência de arquivos**.
5. Aparece no celular a pergunta **"Permitir depuração USB?"**. Marque **"Sempre permitir neste computador"** e toque em **Permitir**.
6. Confira se o computador vê o celular. No Android Studio, o nome do aparelho aparece no seletor de dispositivos, no alto da janela. Pelo terminal, rode `adb devices`: o aparelho deve aparecer como `device`, e não como `unauthorized`.

O `adb` fica em `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`. Se o comando `adb` não for reconhecido, use esse caminho completo ou o **Terminal** do próprio Android Studio.

## 5. Instalar o app e abrir uma vez

**Pelo Android Studio (mais fácil):** escolha o celular no seletor de dispositivos e clique em **Run** (o triângulo verde).

**Pelo terminal (alternativa):** gere o APK em **Build > Build App Bundle(s) / APK(s) > Build APK(s)** e rode:

```powershell
adb install -r android\spike-tts\app\build\outputs\apk\debug\app-debug.apk
```

**Abra o app uma vez.** Ele cria a pasta onde os modelos devem ficar e mostra o caminho completo no alto da tela. A pasta é:

```
/sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
```

Os modelos ainda não estão lá, por isso o app vai avisar que falta o modelo se você tocar no botão. É o esperado.

## 6. Copiar os modelos para o celular

Os modelos **não vão dentro do APK**. Eles são copiados para a pasta do app no celular.

### Pelo Device Explorer do Android Studio (arrastar e soltar)

1. Com o celular conectado, abra **View > Tool Windows > Device Explorer**.
2. No alto do Device Explorer, escolha o seu celular.
3. Navegue até `sdcard` > `Android` > `data` > `com.hubwise.books.spiketts` > `files` > `modelos`. Em alguns aparelhos, `sdcard` aparece como `storage/emulated/0`.
4. No Windows Explorer, abra `android\spike-tts\modelos\`.
5. Arraste **cada pasta de modelo** (`piper-faber`, `piper-cadu`, `kokoro-multi-lang-v1_0`, `kokoro-int8-multi-lang-v1_0`) para dentro de `modelos` no Device Explorer. Se arrastar não funcionar, clique com o botão direito em `modelos`, escolha **Upload...** e selecione a pasta.
6. Espere a cópia terminar. O Kokoro tem quase 400 MB e a pasta `espeak-ng-data` tem centenas de arquivos pequenos, então pode demorar alguns minutos.
7. Clique com o botão direito em `modelos` e escolha **Synchronize** para ver as pastas copiadas.

Não copie a pasta `_downloads`: ela só guarda os arquivos `.tar.bz2`.

### Pelo adb push (alternativa)

Na raiz do repositório, um comando por modelo:

```powershell
adb push android\spike-tts\modelos\piper-faber /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
adb push android\spike-tts\modelos\piper-cadu /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
adb push android\spike-tts\modelos\kokoro-multi-lang-v1_0 /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
adb push android\spike-tts\modelos\kokoro-int8-multi-lang-v1_0 /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
```

Para conferir a cópia:

```powershell
adb shell ls /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/
adb shell ls /sdcard/Android/data/com.hubwise.books.spiketts/files/modelos/piper-faber
```

### Avisos

- **Android 11 ou mais novo:** o gerenciador de arquivos do próprio celular costuma esconder a pasta `Android/data`. Por isso a cópia é feita pelo Device Explorer ou pelo `adb`.
- **Desinstalar o app apaga a pasta e os modelos.** Reinstalar por cima, com **Run** ou `adb install -r`, mantém os modelos.

## 7. Rodar as medições

O app tem um **seletor de voz**, um **seletor de threads** (1, 2 ou 4), o **texto de exemplo** (586 caracteres, editável) e o botão **Gerar e tocar**.

Para cada uma das **12 combinações** (4 vozes × 1, 2 e 4 threads):

1. Escolha a voz e o número de threads. Trocar qualquer um dos dois libera o modelo anterior e zera a contagem de execuções.
2. Toque em **Gerar e tocar** e espere o áudio terminar de tocar. Essa é a **execução 1 (aquecimento)**: ela inclui a carga do modelo e costuma ser mais lenta. **Descarte-a.**
3. Toque mais **3 vezes** (execuções 2, 3 e 4). São as medidas que valem.
4. Depois da execução 4, o painel "Combinação atual" mostra o **RTF médio**, o **pior caso** (o maior RTF das 3 medidas) e o pico de memória. O Logcat recebe uma linha `RESUMO`.
5. Anote os valores em [RESULTADOS.md](RESULTADOS.md).

Dicas para números confiáveis:

- Deixe o celular **carregado**, sem economia de energia e com os outros apps fechados.
- Se o celular esquentar, espere esfriar antes de seguir e anote isso nas observações.
- Mantenha a tela ligada durante a medição.
- Ouça o áudio: a qualidade e a pronúncia de "HubWise Books" vão nas observações.

## 8. Ler os resultados

**Na tela:** o painel "Última execução" mostra os valores da geração mais recente. A lista "Execuções" mostra todas as gerações da combinação atual, com a 1 marcada como aquecimento.

**No Logcat:**

1. No Android Studio, abra **View > Tool Windows > Logcat**.
2. No campo de filtro, digite `tag:SpikeTTS`.

Pelo terminal, use `adb logcat -s SpikeTTS`.

Exemplo de linha de uma execução:

```
voz=piper-faber threads=2 exec=2 carga_ms=reutilizado geracao_ms=5678 audio_s=38.40 rtf=0.15 mem_mb=210 mem_pico_mb=265 primeiro_audio_ms=900 sr_hz=22050 chars=586
```

| Campo | Significado |
|-------|-------------|
| `voz` | Voz usada. |
| `threads` | Número de threads (1, 2 ou 4). |
| `exec` | Número da execução desde a carga do modelo. 1 é o aquecimento. |
| `carga_ms` | Tempo de carga do modelo em milissegundos. `reutilizado` quando o modelo já estava carregado. |
| `geracao_ms` | Tempo de geração do áudio em milissegundos. |
| `audio_s` | Duração do áudio gerado, em segundos. |
| `rtf` | Tempo de geração ÷ duração do áudio. |
| `mem_mb` | Memória (PSS) logo após a carga do modelo, em MB. |
| `mem_pico_mb` | Maior memória (PSS) observada durante a geração, em MB. |
| `primeiro_audio_ms` | Do toque no botão até a primeira frase de áudio pronta. `nao_suportado` se a biblioteca não entregar o áudio em partes. |
| `sr_hz` | Taxa de amostragem do modelo, em Hz. |
| `chars` | Tamanho do texto, em caracteres. |

Outras linhas úteis:

- `carga voz=... carga_ms=... mem_mb=... sr_hz=... falantes=...`: aparece a cada carga de modelo.
- `RESUMO voz=... threads=... medidas=3 rtf_medio=... rtf_pior=... mem_mb=... mem_pico_mb=... primeiro_audio_ms_medio=...`: aparece depois da execução 4.
- `texto_efetivo=...`: o texto enviado à voz, já com o dicionário aplicado. Deve aparecer "Râb-uáiz búks" no lugar de "HubWise Books".
- `voz=... threads=... erro="..."`: uma geração que falhou. A mensagem completa da biblioteca aparece logo acima, com a tag `sherpa-onnx`.

## 9. Como entender os números

**RTF (Real-Time Factor)** é o tempo de geração dividido pela duração do áudio:

- **RTF menor que 1:** a voz gera áudio mais rápido do que se leva para ouvi-lo. É o que se quer.
- **RTF igual a 1:** gera exatamente no tempo real.
- **RTF maior que 1:** gera mais devagar do que o tempo real, e a leitura teria pausas.

Exemplo: se o app leva **6 segundos** para gerar **40 segundos** de fala, o RTF é 6 ÷ 40 = **0,15**. A voz gera cerca de 6,7 vezes mais rápido do que o tempo real.

**Memória (PSS):** PSS é a memória que o app realmente ocupa no celular, incluindo a parte nativa onde o modelo fica. Bibliotecas compartilhadas com outros apps entram divididas. `mem_mb` mostra quanto o modelo ocupa parado. `mem_pico_mb` mostra o máximo durante a geração. O app mede o pico a cada 100 ms, então um pico mais curto que isso pode não aparecer.

**Primeiro áudio:** é o tempo que o usuário esperaria até ouvir a primeira frase. Na execução 1, ele inclui a carga do modelo. Compare só as execuções 2 a 4.

**Threads:** mais threads usam mais núcleos do processador. Num celular de 4 núcleos, 4 threads disputam o processador com o sistema e nem sempre ficam mais rápidas. Anote o número de núcleos do aparelho em RESULTADOS.md.

**Taxa de amostragem:** os modelos Piper geram a 22.050 Hz. A do Kokoro aparece no campo `sr_hz`.

A velocidade da fala é fixa em 1,0 para todas as vozes.

## 10. Medir tamanhos

**Tamanho de cada modelo:** é a soma de todos os arquivos da pasta do modelo, incluindo `espeak-ng-data`. O script `baixar-modelos.ps1` mostra esse valor no final. No Windows Explorer, clique com o botão direito na pasta e escolha **Propriedades**.

**Tamanho do APK sem modelos:** gere o APK em **Build > Build App Bundle(s) / APK(s) > Build APK(s)** e veja o tamanho de `android\spike-tts\app\build\outputs\apk\debug\app-debug.apk`. Esse APK não tem modelos.

O tamanho é quase todo das bibliotecas nativas (sherpa-onnx e onnxruntime). O APK de debug serve de referência, mas não é o tamanho final do produto. Como os modelos ficam fora do APK, o custo real de distribuição é o tamanho do APK **somado** ao tamanho dos modelos.

## 11. Preencher o RESULTADOS.md

Para cada aparelho:

1. Preencha a seção **Aparelhos**. Modelo, versão do Android e RAM estão em **Configurações > Sobre o telefone**. O número de núcleos e o chipset podem ser vistos com:
   ```powershell
   adb shell nproc
   adb shell getprop ro.soc.model
   adb shell getprop ro.board.platform
   ```
2. Copie o bloco de 12 linhas da tabela de desempenho e troque "Aparelho 1" pelo nome do aparelho.
3. Para cada linha, use os valores da linha `RESUMO` e o `carga_ms` da linha `carga ...` daquela combinação.
4. Preencha a tabela de tamanhos (uma vez só).
5. No fim, escreva a conclusão e a recomendação.

## 12. Problemas comuns

**O celular não aparece no Android Studio, ou `adb devices` mostra `unauthorized`**
- Troque o cabo (alguns só carregam) ou a porta USB.
- Confira se a **Depuração USB** está ligada.
- Desconecte e conecte de novo e aceite o pedido "Permitir depuração USB?" no celular.
- Em **Opções do desenvolvedor**, toque em **Revogar autorizações de depuração USB** e conecte de novo.

**O app diz que o modelo não está no aparelho ou está incompleto**
- A mensagem mostra o caminho esperado e os arquivos que faltam.
- Confira se a pasta tem o nome exato da tabela da seção 2 e se está dentro de `modelos`, e não dentro de outra subpasta.
- Confira se a cópia terminou, com `adb shell ls` na pasta do modelo.

**O app fecha ou trava ao carregar o Kokoro**
- O Kokoro normal ocupa quase 400 MB e pode faltar memória em celulares com pouca RAM. Isso é um **resultado** do spike: anote em RESULTADOS.md e teste o **Kokoro pm_santa (int8)**, que é menor.
- Procure no Logcat mensagens de falta de memória (`OutOfMemory`, `lowmemorykiller`).

**Erro "O sherpa-onnx recusou a configuração"**
- Veja no Logcat a mensagem da tag `sherpa-onnx`, logo acima. Ela costuma dizer qual arquivo falta, por exemplo `espeak-ng-data/phontab`.
- Se a mensagem indicar um formato de modelo que a v1.13.8 não entende, anote como "não suportado nesta versão" em RESULTADOS.md. Também é um resultado válido.

**Falha no Gradle Sync**
- **"Unsupported class file major version"** ou erro de versão do Java: abra **File > Settings > Build, Execution, Deployment > Build Tools > Gradle** e, em **Gradle JDK**, escolha um JDK 17 ou 21. O Gradle 8.11.1 não roda com JDK 25.
- **"Could not resolve"** ou erro de download: confira a conexão com a internet. O build precisa de internet, mas o app não.
- **Classes `com.k2fsa.sherpa.onnx` não encontradas:** falta o AAR. Rode `baixar-sherpa-onnx.ps1` (seção 2) e sincronize de novo.
- O projeto não traz `gradlew` nem `gradle-wrapper.jar`. O Android Studio usa o `gradle/wrapper/gradle-wrapper.properties` para baixar o Gradle. Para compilar pela linha de comando, gere o wrapper com `gradle wrapper --gradle-version 8.11.1` (exige o Gradle instalado).
