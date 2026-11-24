# Incremento 3 — Criar (Importação, Processamento e Narração)

Status: construído em 23/11/2026, na branch `incremento-3`, aguardando validação do PO.

## Histórias e critérios de aceite

### H7 · Importar um livro
Como leitor, quero escolher um arquivo do celular para transformá-lo em audiobook.
- [x] "Importar livro" na Início e o "+" da Biblioteca abrem a Importação, em tela cheia, sem barra inferior.
- [x] Uma ação principal, "Selecionar arquivo", com texto de toque (no Android não se arrasta arquivo).
- [x] O seletor mostra 7 arquivos de exemplo, com tipo e tamanho: 3 livros válidos e 4 casos de erro.
- [x] Formato não suportado (.docx) é recusado na hora, com o que aconteceu e o que fazer.
- [x] Livro que já está na biblioteca não é importado de novo; o app avisa e oferece "Abrir livro".
- [x] "Importados recentemente" lista os 3 últimos livros e abre os Detalhes.
- [x] Rodapé informa que o seletor é de demonstração.

### H8 · Acompanhar o processamento
- [x] 4 etapas (Lendo o arquivo, Extraindo o texto, Separando os capítulos, Preparando a biblioteca) com marca de concluída, etapa atual e barra contínua.
- [x] Erros aparecem na etapa em que seriam descobertos: EPUB corrompido ao ler; TXT vazio e PDF escaneado ao extrair o texto. Mensagem explica o problema e o que fazer, com "Escolher outro arquivo".
- [x] "Cancelar" e o voltar pedem confirmação; o processamento pausa enquanto o diálogo está aberto; cancelar não adiciona nada.
- [x] Ao terminar, o livro entra na biblioteca como "Aguardando narração" e aparece o resumo: capa, capítulos, páginas e duração estimada.
- [x] "Configurar narração" segue para a Narração; "Fazer depois" volta para onde o usuário começou.
- [x] Rodapé informa que leitura e conversão são simuladas.

### H9 · Configurar a narração
- [x] As 3 vozes (Santa, Faber, Cadu) com prévia gravada; a escolhida fica marcada.
- [x] Velocidade em 6 posições, com a duração estimada do livro na velocidade escolhida.
- [x] Opção "Usar nos próximos livros" grava voz e velocidade como padrão.
- [x] Livro novo começa com o padrão do usuário; livro já narrado começa com a voz dele.
- [x] "Gerar audiobook" mostra o progresso por capítulo; voltar ou "Cancelar" interrompe sem sair da tela.
- [x] Ao terminar: livro pronto com a voz e a velocidade escolhidas, carregado no player, aba Player aberta e aviso de sucesso.
- [x] Qualquer livro "Aguardando narração" (Início, Biblioteca, Detalhes, menu de ações) abre esta tela.

## Fora do escopo
- Player com controles reais, texto sincronizado, timer e Perfil completo: Incremento 4.
- Leitura real de arquivos e geração real de áudio: Etapa 2 (Android), validadas pelo spike do Kiro.
