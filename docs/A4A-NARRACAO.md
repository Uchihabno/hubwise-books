# A4a · Escolha da narração — histórias, critérios e tarefas

Meta: escolher a voz e a velocidade de cada livro, ouvindo as vozes reais, e definir o padrão dos próximos livros.

O motor que gera o áudio no celular fica para o **A4b**, que depende das medições do teste das vozes (A0, com o Kiro). Assim o A4a não fica parado esperando o teste.

## H1 · Abrir a narração de um livro
1. "Configurar narração" abre a tela Narração. O botão aparece:
   - nos Detalhes;
   - no menu ⋮;
   - no resumo depois de importar;
   - em "Ouvir", quando o livro ainda está sem narração.
2. A tela mostra a capa, o título, o autor e o número de capítulos.

## H2 · Escolher e ouvir as vozes
1. Há 3 vozes, Santa, Faber e Cadu, cada uma com nome e descrição. A escolha é única, e o TalkBack lê qual está selecionada.
2. O ▶ toca uma prévia gravada com o próprio motor da voz, na velocidade escolhida e sem distorcer o tom. Tocar de novo para a prévia.
3. Só uma prévia toca por vez. Ela para ao trocar a velocidade ou ao sair da tela.

## H3 · Escolher a velocidade
1. Os botões − e + percorrem 0.75x, 1.0x, 1.25x, 1.5x, 1.75x e 2.0x.
2. A duração estimada é atualizada na hora ("Duração estimada: 1h 10min em 1.25x").

## H4 · Salvar a escolha
1. "Salvar escolha" grava a voz e a velocidade no livro e avisa que a geração do áudio chega no A4b.
2. "Usar nos próximos livros" transforma a escolha no padrão. A tela de Narração dos próximos livros já abre com ela.

## H5 · Padrões no Perfil
1. O Perfil ganha "Voz padrão" (com prévia) e "Velocidade padrão".

## Tarefas
| # | Tarefa |
|---|---|
| T1 | Catálogo das vozes e velocidades; amostras MP3 do protótipo no app (res/raw) |
| T2 | `VoicePreviewPlayer` (MediaPlayer com velocidade sem mudar o tom, uma prévia por vez) |
| T3 | Preferências: voz e velocidade padrão; ação de salvar a escolha no ViewModel |
| T4 | Tela Narração e rotas a partir dos Detalhes, do menu, do resumo da importação e do "Ouvir" |
| T5 | Voz e velocidade padrão no Perfil; créditos das vozes no Sobre |
| T6 | Testes e capturas |
