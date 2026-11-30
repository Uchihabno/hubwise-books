# A8 — Preparação para publicar (teste fechado na Play Store)

Versão: 1.0.0-beta1 (versionCode 14) · Branch: `etapa2/a8-publicacao`

## Objetivo

Deixar o HubWise Books pronto para entrar no **teste fechado** da Play Store: versão de loja, licenças, backup, política de privacidade, textos da loja e o passo a passo da conta. **Nada é publicado sem o PO.** A loja aberta para todos fica para depois do teste fechado e das decisões pendentes (D1 e R2).

## Decisões do PO (30/11/2026)

| # | Decisão |
|---|---|
| D1 | espeak-ng (GPL-3.0): seguir com **teste fechado** agora e decidir antes da loja aberta (abrir o código ou trocar o componente) |
| D2 | Conta na Play Store **pessoal (CPF)**: exige teste fechado com 12 testadores por 14 dias antes da produção |
| D3 | Backup: **biblioteca, progresso, preferências e dicionário**; ficam de fora textos, capas e voz |
| D4 | Nome **HubWise Books** · identificador **com.hubwise.books** (definitivo) |
| — | Domínio **hubwise.app.br** (Registro.br) e e-mail **Zoho Mail Lite** (`b.souza@`, `contato@`, `suporte@`) |

## Riscos que bloqueiam a loja aberta (não o teste fechado)

| # | Risco | O que falta |
|---|---|---|
| R1 | espeak-ng é GPL-3.0 e vai dentro do app | Decidir D1: publicar o código do app sob GPL-3.0, ou trocar o fonemizador |
| R2 | A voz Faber foi treinada a partir da voz lessac, cujo conjunto de dados tem licença **de pesquisa** | Avaliar com especialista antes de uso comercial; alternativa: voz com base 100% livre (ligado à V1, voz premium) |

Isto não é aconselhamento jurídico; é o levantamento técnico (detalhes em `android/spike-tts/LICENCAS.md`, branch `spike/tts-android`).

## Histórias e critérios de aceite

**H1 · Versão de loja**
- AAB assinado com a chave de upload do PO, código otimizado e embaralhado (R8).
- A chave (`.jks`) e as senhas (`android/app/keystore.properties`) ficam **só no computador do PO**, fora do Git.
- O PO instala o APK de release no celular e confere: importar, ouvir, pausar, modo texto, tela bloqueada.

**H2 · Backup e celular novo**
- O backup do Android leva só banco de dados e preferências.
- Num celular novo, os livros aparecem com o progresso. Reimportar o mesmo arquivo devolve texto e capa sem perder o progresso ("Livro pronto para ouvir de novo").
- No Player, um livro sem texto vindo do backup explica que é preciso importar o mesmo arquivo de novo.

**H3 · Licenças**
- Em Perfil → Sobre e licenças: a lista de componentes, e ao tocar em um, o aviso e o texto completo da licença.

**H4 · Privacidade**
- Página `site/privacidade.html`, a publicar em `hubwise.app.br/privacidade`.
- O app não pede acesso à internet; o Sobre resume a política.

## Como criar a chave de upload (no computador do PO)

1. Android Studio → **Build → Generate Signed App Bundle / APK → Android App Bundle → Create new…**
2. Salve o arquivo como `C:\dev\hubwise-upload.jks`, **fora** da pasta do projeto, com uma senha forte. Alias: `upload`. Validade: 25 anos ou mais.
3. Faça **duas cópias de segurança** do `.jks` e das senhas (ex.: pendrive e gerenciador de senhas). Sem eles, não dá para enviar atualizações.
4. Crie `android/app/keystore.properties` (já ignorado pelo Git):
   ```
   storeFile=C:/dev/hubwise-upload.jks
   storePassword=SUA_SENHA
   keyAlias=upload
   keyPassword=SUA_SENHA
   ```
5. Gere a versão de loja: `.\gradlew bundleRelease` → `build/outputs/bundle/release/hubwise-books-release.aab`.

Na Play Console, use a **Assinatura de apps do Google Play**: o Google guarda a chave final, e a sua é só a de envio (se perder, dá para trocar pelo suporte).

## Passo a passo da Play Console (conta pessoal)

1. **Criar a conta** em play.google.com/console: conta Google, taxa única de US$ 25, verificação de identidade (documento) e de um celular Android.
2. **Criar app**: nome "HubWise Books", idioma português (Brasil), app, gratuito.
3. **Configurar o app** (painel "Configurar o app"):
   - Política de privacidade: `https://hubwise.app.br/privacidade`
   - Acesso ao app: sem login
   - Anúncios: não
   - Classificação de conteúdo: questionário (livros e áudio, sem conteúdo gerado por usuários compartilhado)
   - Público-alvo: 13 anos ou mais (ou 18+)
   - Segurança dos dados: respostas abaixo
   - App de notícias: não · Apps governamentais: não · Saúde: não
4. **Página da loja**: textos abaixo, ícone 512×512, imagem de destaque 1024×500 e pelo menos 2 capturas do celular.
5. **Teste fechado**: criar uma faixa, adicionar os e-mails (lista do Google Groups ou lista de e-mails) de **pelo menos 12 testadores**, enviar o AAB e mandar o link de convite.
6. **14 dias** com os 12 testadores inscritos. Depois o Google libera o pedido de acesso à produção (loja aberta), que depende de R1 e R2.

## Segurança dos dados (respostas sugeridas)

- O app coleta ou compartilha algum dos tipos de dados exigidos? **Não.**
- Os dados são criptografados em trânsito? **Não se aplica** (o app não transmite dados).
- Os usuários podem pedir a exclusão dos dados? Os dados ficam só no aparelho e são apagados ao remover os livros ou desinstalar o app.

## Textos da loja

**Nome:** HubWise Books

**Descrição curta (até 80 caracteres):**
```
Transforme seus livros em audiobooks com voz natural, offline e no seu ritmo.
```

**Descrição completa:**
```
Conhecimento que acompanha você.

O HubWise Books transforma seus livros digitais em audiobooks. Importe um PDF, EPUB ou TXT e ouça com uma voz em português gerada no próprio celular, sem internet e sem enviar seus livros para nenhum servidor.

• Importe PDF, EPUB e TXT, com capítulos separados automaticamente
• Capa real do livro (EPUB e PDF) ou a sua imagem
• Player completo: tela bloqueada, fone Bluetooth, timer para dormir e pulos de 15/30 segundos
• Modo texto: acompanhe a leitura em parágrafos, como no livro, com a frase atual marcada
• Velocidade de 0,75× a 2×, por livro
• Dicionário de pronúncia: ensine a voz a falar nomes do jeito certo
• Biblioteca organizada: Lendo, Na fila, Quero ler e Lidos
• Progresso salvo automaticamente, com tempo ouvido e sequência de dias
• Tema escuro e claro

Sem anúncios, sem cadastro e sem coleta de dados.
```

## Fora do escopo

- Loja aberta (produção): depende de R1, R2 e dos 14 dias de teste fechado.
- Voz premium (V1) e resumo com IA (DESC-01).
