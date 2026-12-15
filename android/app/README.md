# HubWise Books — app Android

App nativo do HubWise Books (Etapa 2), em Kotlin com Jetpack Compose. O protótipo validado está na raiz do repositório (pasta `src/`).

**Situação:** 1.0.0-beta5 em teste fechado na Google Play. As decisões de cada entrega estão em [`docs/DECISOES.md`](../../docs/DECISOES.md).

Para compilar, veja "Como compilar o app" no [README da raiz](../../README.md). A licença do app é a GPL-3.0 (veja o README da raiz).

## Abrir no Android Studio (para quando você quiser mexer)

1. Android Studio → **Open** → escolha a pasta `android/app` (não a raiz do repositório).
2. Espere o "Gradle sync" terminar na primeira vez, o que leva alguns minutos. Se ele oferecer atualizar o Android Gradle Plugin, recuse por enquanto: as versões estão fixadas de propósito.
3. Ligue o celular no cabo com a **Depuração USB** ativa (Opções do desenvolvedor) e aperte o ▶ verde.

## Comandos úteis (terminal, dentro de `android/app`)

| Comando | O que faz |
|---|---|
| `gradlew assembleDebug` | Gera o APK de teste em `build/outputs/apk/debug/` |
| `gradlew testDebugUnitTest` | Roda os testes no computador, sem celular |

No Windows, use `gradlew.bat`. O `ANDROID_HOME` (ou o `local.properties`) precisa apontar para o SDK que o Android Studio instalou.

## Como o código está organizado

```
src/main/java/com/hubwise/books/
├── domain/        o que é um livro e as regras (progresso, situação) — Kotlin puro
├── data/          onde os dados moram: Room (livros), DataStore (preferências), livros de exemplo
├── di/            AppContainer: cria cada peça uma vez e entrega para quem precisa
└── ui/            telas em Compose + AppViewModel
    ├── theme/     cores, fonte e formas (os tokens do protótipo)
    ├── components/ logo, capa, ícones
    ├── splash/ onboarding/ main/   as telas
```

As telas pedem ao `AppViewModel`, que pede aos repositórios. As telas nunca falam direto com o banco.

## Testes (74)

| Arquivo | O que garante |
|---|---|
| `BookRulesTest` | As regras portadas dão os mesmos resultados do protótipo |
| `MappersTest` | Nada se perde ao ir e voltar do banco; dado estranho não derruba o app |
| `DataLayerTest` | Livros de exemplo só na 1ª vez; preferências sobrevivem a fechar o app |
| `AppFlowTest` | Abertura (e toque que pula), apresentação, abas, botão voltar, girar a tela e tema |
| `ScreenshotTest` | Gera capturas das telas em `build/capturas/` para revisão visual |

## Créditos

- Fonte **Montserrat**, SIL Open Font License 1.1 (`LICENCA-MONTSERRAT-OFL.txt`).
- Ícones redesenhados a partir do **Lucide**, licença ISC.
- Livros de exemplo: obras em domínio público.
