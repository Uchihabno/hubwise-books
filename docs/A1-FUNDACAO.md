# A1 · Fundação Android — histórias, critérios e tarefas

Meta: um app instalável no celular que já tem a cara do HubWise Books e a base técnica para os próximos incrementos.

Fora do escopo do A1, e onde cada item entra:
- telas completas de Início, Biblioteca e Detalhes: A2;
- importar arquivos: A3;
- gerar narração: A4;
- player real: A5.

Nas abas, o A1 mostra versões simples que já leem os dados reais do banco. Elas servem para provar que a base funciona, não são o design final.

---

## H1 · Abrir o app e reconhecer a marca

Como leitor, quero abrir o app e reconhecer o HubWise Books, para confiar que estou no app certo.

Critérios de aceite:
1. O ícone na tela inicial do celular é o livro aberto com ondas, sobre o fundo roxo da marca. Em celulares com ícones adaptativos ele também fica correto, inclusive no formato redondo.
2. Ao abrir, aparecem o logo, o nome "HubWise Books" e o slogan "Conhecimento que acompanha você.", com a barra de carregamento.
3. A abertura dura cerca de 2,4 s. Tocar na tela pula a espera.
4. O nome usa a fonte Montserrat.

## H2 · Conhecer o app na primeira vez

Como novo usuário, quero uma apresentação curta na primeira vez, para entender o que o app faz.

Critérios de aceite:
1. São 3 slides com os mesmos textos do protótipo, indicador "1 de 3" e pontos de progresso.
2. Navega por Avançar e Voltar, arrastando para os lados ou tocando nos pontos.
3. "Pular" aparece nos slides 1 e 2. O slide 3 mostra "Começar agora".
4. Depois de concluir ou pular, a apresentação não aparece mais, mesmo fechando o app.
5. Com o TalkBack ligado, cada botão é anunciado com o seu nome.

## H3 · Navegar pelas áreas do app

Como leitor, quero alternar entre Início, Biblioteca, Player e Perfil, para chegar rápido aonde quero.

Critérios de aceite:
1. A barra inferior tem 4 abas com ícone e rótulo. A aba ativa fica destacada com a pílula.
2. O botão voltar do sistema leva para Início quando você está em outra aba. Em Início, ele fecha o app.
3. Ao girar a tela, você continua na mesma aba.
4. O conteúdo provisório de cada aba:
   - Início: saudação e "Continue ouvindo", com o livro em andamento mais recente;
   - Biblioteca: lista dos livros com capa, autor e situação (por exemplo, "26% ouvido");
   - Player: mensagem de que nada está tocando;
   - Perfil: tema e versão.

## H4 · Escolher tema escuro ou claro

Como leitor, quero escolher entre o tema escuro e o claro, para ler confortavelmente.

Critérios de aceite:
1. O tema padrão é o escuro.
2. A chave "Tema escuro" no Perfil troca o tema na hora, em todas as telas.
3. A escolha continua salva depois de fechar o app.
4. As cores são as mesmas do protótipo, em contraste AA.

## H5 · Base de dados (técnica)

Como PO, quero que o app já guarde livros e preferências no aparelho, para que os próximos incrementos só adicionem telas e regras.

Critérios de aceite:
1. Na primeira abertura o app cria os 4 livros de exemplo, com os mesmos capítulos, posições e situações do protótipo.
2. Livros e capítulos ficam no Room. Tema e "apresentação concluída" ficam no DataStore.
3. As regras de progresso do protótipo foram portadas e têm testes: progresso, tempo restante, situação e "Continue ouvindo".
4. As telas não acessam o banco direto: os dados passam pelo ViewModel e pelo `AppContainer`.
5. O projeto compila com um comando só e o APK de teste é gerado.

---

## Tarefas

| # | Tarefa | História |
|---|---|---|
| T1 | Criar o projeto Gradle em `android/app` com as versões fixadas (AGP 8.7, Kotlin 2.0, minSdk 26, compileSdk 35) e o wrapper | H5 |
| T2 | Tema Material 3: cores dos tokens (escuro e claro), Montserrat 400–700, formas e espaçamentos | H1, H4 |
| T3 | Ícone adaptativo e logo em vetor (VectorDrawable) | H1 |
| T4 | Splash em Compose com animação, toque para pular e a API de splash do Android 12 | H1 |
| T5 | Modelo de domínio (`Book`, `Chapter`, `Position`) e regras portadas dos seletores | H5 |
| T6 | Room: entidades, DAO, banco e semeadura dos livros de exemplo | H5 |
| T7 | DataStore: `PrefsRepository` (tema, apresentação concluída) | H2, H4 |
| T8 | `AppContainer` e ViewModels (`AppViewModel`, `LibraryViewModel`) | H5 |
| T9 | Onboarding: 3 slides com `HorizontalPager`, pontos, Pular e Começar agora | H2 |
| T10 | Navigation Compose com 4 abas, barra inferior e voltar do sistema | H3 |
| T11 | Telas provisórias das abas, lendo do ViewModel | H3 |
| T12 | Testes: regras (JUnit), banco e preferências (Robolectric) e fluxo de telas (Compose) | H1–H5 |
| T13 | README do Android (como abrir no Android Studio e instalar no celular) e registro das decisões | — |

## Como o PO valida

1. Instalar o APK no celular. O passo a passo está em `android/app/README.md`.
2. Conferir o ícone, a abertura, a apresentação, as abas e o tema.
3. Fechar o app e abrir de novo: a apresentação não volta e o tema continua o escolhido.
