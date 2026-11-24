# A2 · Biblioteca e Detalhes — histórias, critérios e tarefas

Meta: explorar e organizar a biblioteca com dados reais do banco, com as mesmas regras do Incremento 2 do protótipo.

Fora do escopo do A2:
- Importar arquivos: entra no A3. O botão já existe e avisa isso, para não haver botão sem ação.
- Escolher a voz e gerar a narração: entra no A4. "Configurar narração" avisa isso.
- Tocar o áudio, mini-player e notificação: entram no A5. "Ouvir" já carrega o livro e abre a aba Player, que mostra o livro pronto.

## H1 · Retomar o livro em andamento (Início)
1. "Continue ouvindo" mostra o livro começado, não concluído e com narração, ouvido por último. O card traz capa, título, autor e capítulo atual.
2. Mostra a barra de progresso, a porcentagem e o tempo restante na velocidade do livro.
3. "Continuar" carrega o livro e abre a aba Player. Tocar na capa abre os Detalhes.
4. Sem livro em andamento, aparece um estado vazio com atalho "Abrir biblioteca".

## H2 · Começar um livro novo (Início)
1. Card "Transforme seu livro em audiobook" com o botão "Importar livro". O botão avisa que a importação chega no A3.

## H3 · Minha biblioteca e Descubra (Início)
1. A estante horizontal mostra até 8 livros, com capa e situação. "Ver tudo" abre a Biblioteca.
2. O Descubra lista as 3 obras em domínio público que ainda não estão na biblioteca: *Quincas Borba*, *Senhora* e *O Ateneu*.
3. Tocar numa obra abre uma folha com a sinopse e o botão "Adicionar à biblioteca". O livro entra como "Aguardando narração", fica salvo e sai do Descubra.

## H4 · Encontrar um livro (Biblioteca)
1. A busca por título ou autor não diferencia maiúsculas nem acentos: "memorias" acha "Memórias".
2. Chips de filtro: Todos, Favoritos e só as categorias que existem na biblioteca. Um filtro salvo sem chip vale como "Todos".
3. Ordenar por Mais recentes, Progresso ou Título (A–Z), numa folha de opções.
4. Alternar entre grade e lista.
5. O contador mostra "N livros · ordem". Há dois estados vazios: um sem resultado, com "Limpar filtros", e um para a biblioteca vazia.
6. Visualização, ordenação e filtro continuam iguais ao fechar o app. A busca não fica salva.

## H5 · Organizar um livro (menu de ações)
1. O menu ⋮ oferece: Ouvir (ou Configurar narração), Ver detalhes, Favoritar, Editar informações e Remover.
2. Em Editar, título e autor vazios mostram erro e não salvam. A categoria é escolhida por chips.
3. Remover pede confirmação. Cancelar mantém o livro; confirmar remove, salva e avisa.
4. Remover o livro que está no player esvazia o player.

## H6 · Ver detalhes de um livro
1. Os Detalhes abrem por cima da Início ou da Biblioteca e mantêm a barra inferior na aba de origem.
2. Mostram a capa ampliada, título, autor, categoria, formato, páginas e duração total.
3. A ação principal muda com o estado do livro: Ouvir, Continuar, Ouvir de novo ou Configurar narração.
4. "Recomeçar" pede confirmação e zera o progresso.
5. A lista de capítulos mostra:
   - os capítulos já ouvidos marcados e o atual destacado;
   - tocar no capítulo atual retoma de onde parou;
   - tocar em outro capítulo de um livro já começado pede confirmação.
6. Remover pelos Detalhes volta para a tela anterior. Um livro inexistente mostra "Livro não encontrado".

## H7 · Player provisório (até o A5)
1. A aba Player mostra o livro carregado: capa, título, capítulo atual e progresso, além do aviso de que o áudio chega no A5.
2. Sem livro carregado, aparece um estado vazio com atalho para a Biblioteca.

## Tarefas
| # | Tarefa | História |
|---|---|---|
| T1 | Regras: estado de cada capítulo, busca sem acento, filtro, ordenação, carregar para ouvir, recomeçar, Descubra | H1–H6 |
| T2 | Banco: atualizar livro com `@Update` (nunca REPLACE), remover e adicionar; preferências da biblioteca e livro do player no DataStore | H3–H5, H7 |
| T3 | ViewModel: ações (adicionar, editar, favoritar, remover, recomeçar, ouvir) | H1–H7 |
| T4 | Navegação: Detalhes dentro de cada aba (pilha própria), voltar do sistema | H6 |
| T5 | Telas: Início, Biblioteca, Detalhes e Player provisório; folhas de ações, edição, ordenação e Descubra; diálogos; avisos (snackbar) | H1–H7 |
| T6 | Testes de regras, banco e fluxo de telas, mais capturas | todas |
