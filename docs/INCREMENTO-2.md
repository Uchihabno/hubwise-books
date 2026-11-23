# Incremento 2 — Explorar (Início, Biblioteca e Detalhes)

Status: construído em 23/11/2026, aguardando validação do PO.

## Histórias e critérios de aceite

### H1 · Retomar o livro em andamento (Início)
Como ouvinte, quero ver na abertura o livro que eu estava ouvindo, para continuar de onde parei com um toque.
- [x] "Continue ouvindo" mostra o livro começado, não concluído e com narração, ouvido por último.
- [x] Mostra capítulo atual, barra de progresso, porcentagem e tempo restante.
- [x] "Continuar" carrega o livro no player e abre a aba Player; o mini-player passa a aparecer nas outras telas.
- [x] Sem livro em andamento, aparece um estado vazio com atalho para a Biblioteca.

### H2 · Começar um livro novo (Início)
- [x] Card "Transforme seu livro em audiobook" com botão "Importar livro".
- [x] Como a importação é do Incremento 3, o botão avisa isso (não há botão sem ação).

### H3 · Descobrir obras em domínio público (Início)
- [x] "Descubra" lista obras que ainda não estão na biblioteca, com autor e ano.
- [x] Tocar abre um sheet com sinopse e "Adicionar à biblioteca".
- [x] O livro adicionado entra como "Aguardando narração", fica salvo e sai do Descubra.

### H4 · Encontrar um livro (Biblioteca)
- [x] Busca por título ou autor, sem diferenciar maiúsculas nem acentos ("memorias" acha "Memórias").
- [x] Chips: Todos, Favoritos e as categorias presentes na biblioteca.
- [x] Ordenar por mais recentes, progresso ou título (A–Z), num sheet.
- [x] Alternar entre grade e lista.
- [x] Contador de resultados; estado vazio com "Limpar filtros"; estado de biblioteca vazia.
- [x] Visualização, ordenação e filtro continuam iguais ao recarregar. A busca não fica salva.

### H5 · Organizar um livro (Biblioteca e Detalhes)
- [x] Menu de ações: Ouvir (ou Configurar narração), Ver detalhes, Favoritar, Editar informações, Remover.
- [x] Editar título, autor e categoria; título e autor vazios mostram erro e não salvam.
- [x] Remover pede confirmação; cancelar mantém o livro; confirmar remove e salva.
- [x] Remover o livro que está no player esvazia o player e tira o mini-player.

### H6 · Ver detalhes de um livro
- [x] Abre por cima da Início ou da Biblioteca e mantém a barra inferior e o mini-player.
- [x] Capa ampliada, título, autor, categoria, formato, páginas e duração total.
- [x] Ação principal muda com o estado: Ouvir, Continuar, Ouvir de novo ou Configurar narração.
- [x] "Recomeçar" pede confirmação e zera o progresso.
- [x] Lista de capítulos com os ouvidos marcados e o atual destacado; tocar num capítulo começa a ouvir dali.
- [x] Remover pelos Detalhes volta para a tela anterior; livro inexistente mostra "Livro não encontrado".

## Fora do escopo (próximos incrementos)
- Importação, processamento e escolha de voz/narração: Incremento 3.
- Controles de reprodução, timer, texto sincronizado e Perfil completo: Incremento 4.
