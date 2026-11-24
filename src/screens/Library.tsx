/* =============================================================
   Biblioteca (Incremento 2).
   Busca (título ou autor, sem diferenciar acento), filtro por
   chip, ordenação, grade ou lista e menu de ações por livro.
   Visualização, ordenação e filtro ficam salvos nas preferências.
   A busca NÃO fica salva: ao voltar, a lista aparece completa.
   ============================================================= */

import { useState } from 'react';
import { ArrowDownWideNarrow, Check, Plus, EllipsisVertical, LayoutGrid, List, Search, SearchX, Sparkles } from 'lucide-react';
import { Chip, IconButton, TextField, Button } from '../components/controls';
import { EmptyState, TopBar } from '../components/layout';
import { Cover } from '../components/Cover';
import { ProgressBar } from '../components/progress';
import { BottomSheet } from '../components/overlays';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { filterBooks, progressOf, sortBooks, statusLabel } from '../state/selectors';
import { CATEGORIES } from '../types';
import type { Book, LibraryFilter, LibrarySort } from '../types';
import { useBookActions } from '../features/useBookActions';
import './Library.css';

const SORTS: Array<{ value: LibrarySort; label: string }> = [
  { value: 'recent', label: 'Mais recentes' },
  { value: 'progress', label: 'Progresso' },
  { value: 'title', label: 'Título (A–Z)' },
];

export function Library() {
  const { state, dispatch } = useStore();
  const { push } = useNav();
  const actions = useBookActions();
  const [query, setQuery] = useState('');
  const [sortOpen, setSortOpen] = useState(false);
  const { libraryView: view, librarySort: sort, libraryFilter: filter } = state.prefs;

  const setPref = (patch: Partial<typeof state.prefs>) => dispatch({ type: 'prefs/update', patch });
  // Só mostra chips de categorias que existem na biblioteca
  const categories = CATEGORIES.filter((c) => state.books.some((b) => b.category === c));
  const chips: Array<{ value: LibraryFilter; label: string }> = [
    { value: 'all', label: 'Todos' },
    { value: 'favorites', label: 'Favoritos' },
    ...categories.map((c) => ({ value: c as LibraryFilter, label: c })),
  ];
  // Revisão (achado 2): filtro salvo que não tem mais chip (ex.: a categoria
  // ficou sem livros) passa a valer como "Todos", em vez de esconder tudo.
  const activeFilter: LibraryFilter = chips.some((c) => c.value === filter) ? filter : 'all';
  const books = sortBooks(filterBooks(state.books, query, activeFilter), sort);
  const clearFilters = () => {
    setQuery('');
    setPref({ libraryFilter: 'all' });
  };

  return (
    <div className="screen-scroll enter-fade">
      <TopBar
        large
        title="Biblioteca"
        actions={
          <>
            <IconButton icon={Plus} label="Importar livro" onClick={() => push({ name: 'import' })} />
            <IconButton icon={ArrowDownWideNarrow} label="Ordenar" onClick={() => setSortOpen(true)} />
            <IconButton
              icon={view === 'grid' ? List : LayoutGrid}
              label={view === 'grid' ? 'Mostrar em lista' : 'Mostrar em grade'}
              onClick={() => setPref({ libraryView: view === 'grid' ? 'list' : 'grid' })}
            />
          </>
        }
      />
      <div className="screen-pad library">
        <TextField
          type="search"
          label="Buscar na biblioteca"
          hideLabel
          icon={Search}
          placeholder="Buscar por título ou autor"
          value={query}
          onChange={setQuery}
          clearLabel="Limpar busca"
        />
        <div className="chip-row library__chips" role="group" aria-label="Filtrar">
          {chips.map((c) => (
            <Chip key={c.value} selected={activeFilter === c.value} onClick={() => setPref({ libraryFilter: c.value })}>
              {c.label}
            </Chip>
          ))}
        </div>
        {books.length > 0 && (
          <p className="t-caption c-2 library__count" aria-live="polite">
            {books.length === 1 ? '1 livro' : `${books.length} livros`} · {SORTS.find((s) => s.value === sort)?.label}
          </p>
        )}

        {state.books.length === 0 ? (
          <EmptyState
            icon={Sparkles}
            title="Sua biblioteca está vazia"
            description="Importe um PDF, EPUB ou TXT, ou adicione um clássico pelo Descubra, na tela Início."
            action={
              <Button variant="tonal" size="sm" onClick={() => push({ name: 'import' })}>
                Importar livro
              </Button>
            }
          />
        ) : books.length === 0 ? (
          <EmptyState
            icon={SearchX}
            title="Nenhum livro encontrado"
            description="Tente outro título ou autor, ou limpe os filtros."
            action={
              <Button variant="tonal" size="sm" onClick={clearFilters}>
                Limpar filtros
              </Button>
            }
          />
        ) : view === 'grid' ? (
          <ul className="lib-grid">
            {books.map((b) => (
              <li key={b.id}>
                <BookTile book={b} onOpen={() => push({ name: 'details', bookId: b.id })} onMore={() => actions.openMenu(b.id)} />
              </li>
            ))}
          </ul>
        ) : (
          <ul className="lib-list">
            {books.map((b) => (
              <li key={b.id}>
                <BookRow book={b} onOpen={() => push({ name: 'details', bookId: b.id })} onMore={() => actions.openMenu(b.id)} />
              </li>
            ))}
          </ul>
        )}
      </div>

      <BottomSheet open={sortOpen} onClose={() => setSortOpen(false)} title="Ordenar por">
        <div className="action-list" role="radiogroup" aria-label="Ordenar por">
          {SORTS.map((s) => (
            <button
              key={s.value}
              type="button"
              role="radio"
              aria-checked={sort === s.value}
              className="action-row"
              onClick={() => {
                setPref({ librarySort: s.value });
                setSortOpen(false);
              }}
            >
              <span className="t-body sort-label">{s.label}</span>
              {sort === s.value && <Check size={20} className="sort-check" aria-hidden="true" />}
            </button>
          ))}
        </div>
      </BottomSheet>
      {actions.element}
    </div>
  );
}

interface ItemProps {
  book: Book;
  onOpen: () => void;
  onMore: () => void;
}

function BookTile({ book, onOpen, onMore }: ItemProps) {
  return (
    <div className="tile">
      <button type="button" className="tile__open" onClick={onOpen} aria-label={`${book.title}, ${book.author}. ${statusLabel(book)}`}>
        <Cover title={book.title} author={book.author} art={book.cover} width={150} />
        {book.status === 'ready' && !book.completed && progressOf(book) > 0 && (
          <ProgressBar value={progressOf(book)} thin label={`Progresso de ${book.title}`} />
        )}
        <span className="t-label tile__title">{book.title}</span>
        <span className="t-caption c-2 tile__meta">{statusLabel(book)}</span>
      </button>
      <IconButton icon={EllipsisVertical} label={`Mais ações: ${book.title}`} className="tile__more" onClick={onMore} />
    </div>
  );
}

function BookRow({ book, onOpen, onMore }: ItemProps) {
  return (
    <div className="row">
      <button type="button" className="row__open" onClick={onOpen}>
        <Cover title={book.title} author={book.author} art={book.cover} width={52} showText={false} decorative />
        <span className="row__text">
          <span className="t-label row__title">{book.title}</span>
          <span className="t-caption c-2">{book.author}</span>
          <span className={`t-caption row__status ${book.status === 'needs-narration' ? 'is-waiting' : ''}`}>{statusLabel(book)}</span>
        </span>
      </button>
      <IconButton icon={EllipsisVertical} label={`Mais ações: ${book.title}`} onClick={onMore} />
    </div>
  );
}
