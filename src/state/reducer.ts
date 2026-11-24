/* =============================================================
   Reducer: função pura (estado atual + ação) → novo estado.
   "Pura" = não acessa tela, rede nem armazenamento. Isso deixa a
   lógica previsível e testável, separada dos efeitos colaterais
   (salvar, tocar áudio), que ficam em hooks.
   ============================================================= */

import type { Action } from './actions';
import type { AppState, Book } from '../types';
import { createInitialState } from './initialState';

/** Aplica uma mudança só no livro com aquele id. */
function mapBook(books: Book[], id: string, fn: (b: Book) => Book): Book[] {
  return books.map((b) => (b.id === id ? fn(b) : b));
}

export function reducer(state: AppState, action: Action): AppState {
  switch (action.type) {
    case 'onboarding/complete':
      return { ...state, onboardingDone: true };

    case 'prefs/update':
      return { ...state, prefs: { ...state.prefs, ...action.patch } };

    case 'book/toggleFavorite':
      return {
        ...state,
        books: state.books.map((b) => (b.id === action.bookId ? { ...b, favorite: !b.favorite } : b)),
      };

    case 'demo/reset':
      return createInitialState();

    case 'state/hydrate':
      return action.state;

    case 'book/update': {
      const patch = { ...action.patch };
      // título e autor nunca ficam vazios
      if (patch.title !== undefined && !patch.title.trim()) delete patch.title;
      if (patch.author !== undefined && !patch.author.trim()) delete patch.author;
      return { ...state, books: mapBook(state.books, action.bookId, (b) => ({ ...b, ...patch })) };
    }

    case 'book/remove':
      return {
        ...state,
        books: state.books.filter((b) => b.id !== action.bookId),
        // se o livro estava no player, o player fica vazio
        player: state.player.bookId === action.bookId ? { ...state.player, bookId: null, isPlaying: false } : state.player,
      };

    case 'book/add':
      if (state.books.some((b) => b.id === action.book.id)) return state; // já está na biblioteca
      return { ...state, books: [action.book, ...state.books] };

    case 'book/restart':
      return {
        ...state,
        books: mapBook(state.books, action.bookId, (b) => ({ ...b, position: { chapterIndex: 0, sec: 0 }, completed: false })),
      };

    case 'book/setNarration':
      return {
        ...state,
        books: mapBook(state.books, action.bookId, (b) => ({ ...b, voice: action.voice, speed: action.speed, status: 'ready' })),
      };

    case 'player/load': {
      const book = state.books.find((b) => b.id === action.bookId);
      if (!book || book.status !== 'ready') return state; // sem narração configurada, não toca
      const startChapter =
        action.chapterIndex !== undefined && action.chapterIndex >= 0 && action.chapterIndex < book.chapters.length
          ? action.chapterIndex
          : undefined;
      return {
        ...state,
        books: mapBook(state.books, book.id, (b) => ({
          ...b,
          lastPlayedAt: action.at,
          // livro concluído recomeça; capítulo escolhido começa do início dele
          ...(startChapter !== undefined
            ? { position: { chapterIndex: startChapter, sec: 0 }, completed: false }
            : b.completed
              ? { position: { chapterIndex: 0, sec: 0 }, completed: false }
              : {}),
        })),
        player: { ...state.player, bookId: book.id },
      };
    }

    default:
      return state;
  }
}
