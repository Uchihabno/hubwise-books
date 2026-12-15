# HubWise Books

> "Conhecimento que acompanha você."

App Android que transforma livros em PDF, EPUB ou TXT em audiobooks, com voz natural gerada no próprio celular, sem internet. Faz parte do ecossistema HubWise.

**Situação:** versão 1.0.0-beta5 em teste fechado na Google Play (dezembro de 2026).

Site e política de privacidade: [hubwise.app.br](https://hubwise.app.br)

## O que tem neste repositório

| Pasta | O que é |
|---|---|
| `android/app/` | O app Android (Kotlin + Jetpack Compose). Veja o [README do app](android/app/README.md) |
| `src/` | O protótipo interativo (React + TypeScript) que validou a experiência antes do app |
| `docs/` | Decisões técnicas e de produto (`DECISOES.md`), planos e documentação de cada entrega |
| `site/` | O site hubwise.app.br |

## Como compilar o app

Pré-requisitos: Android SDK (o do Android Studio serve) e **Java 17**.

O motor de voz e a voz não ficam no Git, por causa do tamanho:

1. **Motor de voz:** baixe `sherpa-onnx-1.13.8.aar` da página de versões do [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.13.8) e coloque em `android/app/libs/`. Confira o SHA-256: `633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96`.
2. **Voz:** rode o script, que baixa a voz e confere o SHA-256:
   - Windows: `powershell -ExecutionPolicy Bypass -File android\app\scripts\preparar-voz.ps1`
   - Linux: `bash android/app/scripts/preparar-voz.sh` (no macOS, troque `sha256sum` por `shasum -a 256` no script)
3. Dentro de `android/app`, rode `./gradlew assembleRelease`.

**Código-fonte dos componentes nativos:** o AAR do sherpa-onnx é compilado a partir da tag [v1.13.8](https://github.com/k2-fsa/sherpa-onnx/tree/v1.13.8) (scripts `build-android-*.sh` do próprio projeto), que inclui o eSpeak NG do fork [csukuangfj/espeak-ng, commit ed530aa](https://github.com/csukuangfj/espeak-ng/tree/ed530aa113046142eb5115cf2fc9157854d0ffe1). Se algum desses endereços sair do ar, peça o código-fonte por suporte@hubwise.app.br.

Sem o arquivo `keystore.properties`, o build sai assinado com uma chave de teste. Essa chave serve para instalar no seu celular, mas não para publicar.

## Licença

Copyright (C) 2026 Bruno Cardoso de Souza

Este programa é software livre: você pode redistribuí-lo e modificá-lo sob os termos da **GNU General Public License, versão 3** ou (a seu critério) qualquer versão posterior, publicada pela Free Software Foundation. Ele é distribuído na esperança de ser útil, mas **sem nenhuma garantia**, nem mesmo a garantia implícita de comerciabilidade ou de adequação a uma finalidade específica. O texto completo está em [LICENSE](LICENSE).

O app é GPL porque usa o **eSpeak NG** (GPL-3.0) para gerar a pronúncia. Os demais componentes de terceiros, com as licenças de cada um, estão listados no app, em Perfil → Sobre → Licenças de código aberto.

**Marca:** o nome "HubWise", "HubWise Books", o logotipo e o ícone pertencem a Bruno Cardoso de Souza (HubWise Brasil) e **não** fazem parte da licença GPL. Se você publicar uma versão modificada, use outro nome e outro ícone.
