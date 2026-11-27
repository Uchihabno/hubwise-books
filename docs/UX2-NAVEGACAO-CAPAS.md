# UX 2.0 — Player em tela cheia, Perfil em grupos, leitura serifada e capas reais

Versão: 0.9.0-ux2 · Branch: `etapa2/ux2` · Base: auditoria de UX feita sobre as capturas do A7 e o canvas de mockups "UX 2.0" (4 telas).

## Objetivo

Deixar o app com cara de app de audiobook de verdade: o livro que está tocando ganha a tela inteira, as configurações saem do caminho de quem só quer ouvir, a leitura fica confortável e cada livro aparece com a própria capa.

## Decisões do PO (aprovadas em 26/11/2026)

| # | Decisão |
|---|---|
| D1 | Player em tela cheia, aberto pelo mini player. A barra inferior fica com 3 abas: Início, Biblioteca, Perfil |
| D2 | A tela "Narração" sai. Voz e velocidade **do livro** ficam nos atalhos do Player; o **padrão** dos próximos livros fica no Perfil |
| D3 | Fonte serifada (Literata) no modo texto |
| D4 | Capas reais: EPUB usa a capa do arquivo; PDF usa a 1ª página; TXT continua com a capa gerada. Livros já importados ganham capa reimportando o mesmo arquivo (o progresso fica) ou por "Trocar capa" com uma imagem da galeria. Capa guardada reduzida (~100 KB). A capa real aparece também na notificação e na tela de bloqueio |

## Histórias e critérios de aceite

**H1 · Player em tela cheia (D1)**
- Tocar no mini player abre o Player ocupando a tela, sem barra inferior e sem mini player.
- ⌄ (ou o voltar do sistema) minimiza e volta para onde eu estava.
- Capa grande, título e autor; barra do capítulo com tempos; botão de tocar claro e grande.
- Quatro atalhos: Capítulos, Texto, Voz e velocidade, Timer.
- Abrir os detalhes do livro pelo Player e voltar retorna ao Player.

**H2 · Narração sem tela própria (D2)**
- "Voz e velocidade" no Player muda o livro na hora (tocando, continua do mesmo trecho).
- Perfil → Ouvir → "Voz e velocidade padrão" define o que os próximos livros recebem.
- Livro de exemplo sem texto: tocar em "Como ouvir este livro" mostra um aviso explicando que é preciso importar o arquivo.
- Perfil organizado em grupos: Seu tempo ouvindo · Ouvir (voz padrão, Pronúncia) · App (Tema escuro, Sobre e licenças).

**H3 · Leitura confortável (D3)**
- No modo texto o topo fica compacto (capinha, título, capítulo) e o texto ganha a altura da tela.
- O botão "Aa" mostra e esconde A−/A/A+; o tamanho fica salvo.
- O texto usa Literata.

**H4 · Capas reais (D4)**
- EPUB: a capa declarada no arquivo (EPUB 3 `cover-image`, EPUB 2 `meta name="cover"`, página de capa do `guide` ou imagem com "cover" no nome).
- PDF: a 1ª página desenhada como imagem.
- Reimportar um arquivo já importado, num livro sem capa real, mostra "Capa atualizada" e mantém o progresso.
- ⋮ → "Trocar capa" abre a galeria do sistema (sem pedir permissão).
- A capa real aparece no Início, na Biblioteca, nos Detalhes, no Player, na notificação e na tela de bloqueio.

**H5 · Início mais direto**
- Topo com minutos ouvidos hoje e sequência de dias, e um botão "+" para importar.
- Cartão "Continue ouvindo" maior.
- O banner grande de importar só aparece enquanto ainda não há livro importado.

## Fora do escopo

- Buscar capas na internet (o app continua 100% offline).
- Capa para TXT (continua a gerada).
- Voz premium (V1) e preparação para publicar (A8).
