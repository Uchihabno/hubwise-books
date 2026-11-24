# Licenças dos componentes do Spike TTS

> **Isto não é aconselhamento jurídico.** É um levantamento técnico para orientar a conversa com quem cuida da parte legal do produto. As licenças foram lidas nas fontes indicadas em 24/11/2026. O que não pôde ser lido está marcado como **não confirmado**.

O spike é um app de teste e não é distribuído a terceiros. Os riscos abaixo são do **produto**, e o objetivo é deixá-los documentados.

## Resumo

| Componente | Versão | Licença | Onde fica | Status |
|------------|--------|---------|-----------|--------|
| sherpa-onnx | v1.13.8 | Apache-2.0 | **Dentro do APK** (bibliotecas nativas e classes Kotlin do AAR) | Confirmado |
| onnxruntime | provavelmente 1.28.2 (a confirmar) | MIT (a confirmar) | **Dentro do APK** (`libonnxruntime.so`) | **Não confirmado** |
| espeak-ng (código) | fork `csukuangfj/espeak-ng`, commit `ed530aa` | **GPL-3.0-or-later** | **Dentro do APK** (compilado na biblioteca nativa do sherpa-onnx) | Licença confirmada; forma de ligação a confirmar |
| espeak-ng-data (dados) | a que vem nos pacotes de modelo | GPL-3.0-or-later (a confirmar) | Fora do APK (pasta de cada modelo) | **Não confirmado** |
| Piper pt_BR faber (medium) | pacote `vits-piper-pt_BR-faber-medium` | MIT (repositório) + dataset CC0 + **base lessac (licença de pesquisa)** | Fora do APK | Confirmado, **com risco** |
| Piper pt_BR cadu (medium) | pacote `vits-piper-pt_BR-cadu-medium` | MIT (repositório) + dataset CC0 + **base lessac (licença de pesquisa)** | Fora do APK | Confirmado, **com risco** |
| Kokoro multilíngue v1.0, voz pm_santa | Kokoro-82M v1.0, pacote `kokoro-multi-lang-v1_0` | Apache-2.0 | Fora do APK | Confirmado |
| Kokoro multilíngue v1.0 int8 | pacote `kokoro-int8-multi-lang-v1_0` | Apache-2.0 (mesmo `LICENSE`) | Fora do APK | Confirmado em parte |
| AndroidX, Jetpack Compose, Kotlin | versões do `libs.versions.toml` | Apache-2.0 | Dentro do APK | Não detalhado (licença conhecida e permissiva) |

## Detalhes por componente

### sherpa-onnx v1.13.8

- **Licença:** Apache-2.0. Lida no arquivo `LICENSE` da tag v1.13.8: https://github.com/k2-fsa/sherpa-onnx/blob/v1.13.8/LICENSE
- **No APK:** `libsherpa-onnx-jni.so`, `libsherpa-onnx-c-api.so`, `libsherpa-onnx-cxx-api.so` e as classes Kotlin `com.k2fsa.sherpa.onnx`, vindas de `sherpa-onnx-1.13.8.aar`.
- **Obrigações:** manter o aviso de licença e de copyright ao redistribuir.

### onnxruntime

- **Versão:** o script `build-android-arm64-v8a.sh` da tag v1.13.8 usa por padrão `onnxruntime_version=1.28.2`. Não foi confirmado se o AAR publicado usou essa versão.
- **Licença esperada:** MIT. **Não confirmado na fonte:** as páginas do repositório `microsoft/onnxruntime` retornaram erro 404 durante a consulta.
- **No APK:** `libonnxruntime.so`.
- **Falta verificar:** abrir o arquivo `LICENSE` do onnxruntime na versão exata e conferir os avisos de terceiros (`ThirdPartyNotices`).

### espeak-ng (código)

- **Licença:** GPL versão 3 ou posterior. Lida na seção "License Information" do README do fork usado pelo sherpa-onnx: https://github.com/csukuangfj/espeak-ng/blob/ed530aa113046142eb5115cf2fc9157854d0ffe1/README.md. O arquivo `getopt.c` é BSD-2-Clause, mas só é usado no Windows.
- **Como entra:** o arquivo `cmake/espeak-ng-for-piper.cmake` da tag v1.13.8 baixa esse fork no commit `ed530aa` e o compila como **biblioteca estática** (`BUILD_SHARED_LIBS OFF`), ligada às bibliotecas nativas do sherpa-onnx.
- **No APK:** sim, dentro das bibliotecas nativas do sherpa-onnx. **A confirmar:** em qual `.so` exatamente.
- Veja a seção "Risco R1" abaixo.

### espeak-ng-data (dados)

- São os dicionários e tabelas de fonemas do espeak-ng (`phontab`, `phonindex`, `phondata`, `intonations` e dicionários de idioma). Vêm dentro de cada pacote de modelo, na pasta `espeak-ng-data`.
- **Licença:** fazem parte do projeto espeak-ng, então presume-se GPL-3.0-or-later. **Não confirmado:** a licença de cada arquivo de dados não foi verificada separadamente.
- **No APK:** não. Ficam na pasta do modelo, copiada para o celular. No produto, irão junto com os modelos distribuídos.

### Piper pt_BR faber e cadu (medium)

- **Repositório das vozes Piper:** `rhasspy/piper-voices`, que declara `license: mit` no README: https://huggingface.co/rhasspy/piper-voices
- **Dataset de treino**, conforme o `MODEL_CARD` de cada pacote:
  - faber: https://github.com/NabuCasa/voice-datasets, licença **CC0**;
  - cadu: https://github.com/OHF-Voice/voice-datasets, licença **CC0**.
- **Base do treino:** os dois são "Finetuned from U.S. English lessac voice (medium quality)". O `MODEL_CARD` da voz lessac (https://huggingface.co/rhasspy/piper-voices/blob/main/en/en_US/lessac/medium/MODEL_CARD) aponta para o dataset **Lessac Blizzard 2013**. A licença desse dataset (https://www.cstr.ed.ac.uk/projects/blizzard/2013/lessac_blizzard2013/license.html) é um **"Research Licence Agreement"**, concedido "for Research Purposes only", com titularidade da Voice Factory International e da Lessac Technologies.
- **Conversão para sherpa-onnx:** os pacotes do release `tts-models` são conversões feitas pelo projeto sherpa-onnx.
- **Risco:** veja a seção "Risco: base lessac" abaixo.

### Kokoro multilíngue v1.0 (voz pm_santa) e a versão int8

- **Modelo original:** Kokoro-82M v1.0, de `hexgrad`. O cartão do modelo declara `license: apache-2.0` e diz "Apache-licensed weights": https://huggingface.co/hexgrad/Kokoro-82M
- **Pacote do sherpa-onnx:** o pacote `kokoro-multi-lang-v1_0` traz um arquivo `LICENSE` com o texto da Apache License 2.0 (lido em https://huggingface.co/csukuangfj/kokoro-multi-lang-v1_0/blob/main/LICENSE).
- **Versão int8:** o pacote `kokoro-int8-multi-lang-v1_0` traz um `LICENSE` do mesmo tamanho (11.358 bytes). O conteúdo foi lido só no pacote normal. A int8 é uma quantização do mesmo modelo, feita pelo projeto sherpa-onnx.
- **Voz pm_santa:** faz parte das 54 vozes do Kokoro-82M v1.0. Não foi encontrada licença separada para as vozes.
- **Dados de treino com atribuição:** o cartão do Kokoro-82M informa que o treino usou áudio sob **CC BY 3.0** (Koniwa, menos de 1 h) e **CC BY 4.0** (SIWIS, menos de 11 h). O cartão lista essas fontes na seção "Creative Commons Attribution". **A avaliar:** se o produto precisa repetir essa atribuição.
- **No APK:** não. Os modelos ficam na pasta do app no celular.

## Risco R1: espeak-ng (GPL-3.0)

1. **Onde aparece:**
   - **código:** compilado como biblioteca estática e ligado às bibliotecas nativas do sherpa-onnx, que vão **dentro do APK**;
   - **dados:** a pasta `espeak-ng-data`, que vai **fora do APK**, junto com cada modelo.
2. **Versão escolhida e motivo:** sherpa-onnx **v1.13.8**, a última 1.x. As vozes foram aprovadas com fonemização pelo espeak-ng (Kokoro via `espeakng_loader`, Piper com espeak-ng embutido). A v2.0.0 do sherpa-onnx deixou de usar o espeak-ng e poderia mudar a pronúncia. Detalhes em `.kiro/specs/spike-tts-android/design.md`, seção 3.
3. **Redistribuição no APK:** sim, para o código. A licença do espeak-ng é GPL-3.0-or-later, uma licença copyleft.
4. **Efeito possível sobre o produto:** distribuir um app com código GPL ligado a ele pode trazer obrigações, por exemplo oferecer o código-fonte correspondente sob a GPL. Isso precisa ser **avaliado com apoio jurídico**. Este documento não conclui nada sobre isso.
5. **Alternativas a estudar fora do spike, sem decisão agora:**
   - sherpa-onnx 2.x com léxicos próprios em português, no lugar do espeak-ng (é preciso medir de novo a pronúncia);
   - outro fonemizador com licença permissiva;
   - isolar o espeak-ng num componente separado. A viabilidade jurídica disso também precisa de avaliação.

## Risco: base lessac das vozes Piper (achado deste levantamento)

- As vozes faber e cadu foram **ajustadas a partir da voz inglesa lessac**, treinada com o dataset Lessac Blizzard 2013.
- A licença desse dataset é **só para pesquisa**.
- Os datasets próprios de faber e cadu são CC0, e o repositório das vozes Piper declara MIT. Mesmo assim, **não está claro** se a restrição do dataset lessac se estende aos modelos derivados. É uma questão jurídica em aberto.
- **Sugestão:** acrescentar este item à lista de riscos do projeto, junto com o R1 e o R4, e levá-lo à mesma avaliação jurídica. O Kokoro (Apache-2.0) não tem esse problema.

## O que falta verificar

1. Licença e versão do onnxruntime incluído no AAR, com o arquivo `ThirdPartyNotices`.
2. Em qual biblioteca nativa do AAR o espeak-ng é ligado.
3. Licença dos arquivos de `espeak-ng-data`.
4. Conteúdo do `LICENSE` do pacote Kokoro int8.
5. Se a licença do dataset lessac afeta o uso comercial de faber e cadu.
6. Se o produto precisa da atribuição CC BY dos dados de treino do Kokoro.
