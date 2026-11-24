/* =============================================================
   Reducer: função pura (estado atual + ação) → novo estado.
   "Pura" = não acessa tela, rede nem armazenamento. Isso deixa a
   lógica previsível e testável, separada dos efeitos colaterais
   (salvar, tocar áudio), que ficam em hooks.
   ============================================================= */

import type { Action } from './actions';
import type { AppState, Book, SleepTimer } from '../types';
import { createInitialState } from './initialState';

const clampSec = (sec: number, max: number) => Math.min(Math.max(0, sec), Math.max(0, max));

const loadedBook = (state: AppState): Book | undefined => state.books.find((b) => b.id === state.player.bookId);

/** Aplica uma mudança no livro carregado no player (se houver). */
function withLoaded(state: AppState, fn: (b: Book) => Book): AppState {
  const book = loadedBook(state);
  return book ? { ...state, books: mapBook(state.books, book.id, fn) } : state;
}

/** Anda `delta` segundos de áudio a partir da posição atual, atravessando capítulos. */
function skip(b: Book, delta: number): Book['position'] {
  let { chapterIndex, sec } = b.position;
  sec += delta;
  while (sec < 0 && chapterIndex > 0) {
    chapterIndex -= 1;
    sec += b.chapters[chapterIndex].durationSec;
  }
  while (chapterIndex < b.chapters.length - 1 && sec > b.chapters[chapterIndex].durationSec) {
    sec -= b.chapters[chapterIndex].durationSec;
    chapterIndex += 1;
  }
  return { chapterIndex, sec: clampSec(sec, b.chapters[chapterIndex].durationSec) };
}

/**
 * Uma batida do relógio do player (Incremento 4).
 * Regras: o áudio anda realSec × velocidade; ao fim do capítulo segue para o
 * próximo (ou pausa, se "pausa entre capítulos" estiver ligada); ao fim do livro
 * marca concluído e pausa. O timer de desligamento conta em tempo de relógio.
 * Estatística: soma o tempo de relógio ouvido.
 */
function tick(state: AppState, realSec: number): AppState {
  const book = loadedBook(state);
  if (!state.player.isPlaying || !book || realSec <= 0) return state;
  let { chapterIndex, sec } = book.position;
  let isPlaying: boolean = state.player.isPlaying;
  let sleepTimer: SleepTimer = state.player.sleepTimer;
  let completed = false;
  const chapter = book.chapters[chapterIndex];
  sec += realSec * book.speed;

  if (sec >= chapter.durationSec) {
    const last = chapterIndex >= book.chapters.length - 1;
    if (last) {
      sec = chapter.durationSec;
      completed = true;
      isPlaying = false;
    } else {
      // Revisão do Inc. 4 (M2): o que sobrou da batida continua no próximo capítulo
      const leftover = sec - chapter.durationSec;
      chapterIndex += 1;
      sec = Math.min(leftover, book.chapters[chapterIndex].durationSec);
      if (state.prefs.pauseBetweenChapters) isPlaying = false;
    }
    if (sleepTimer.mode === 'chapter') {
      isPlaying = false;
      sleepTimer = { mode: 'off', remainingSec: 0 };
    }
  }
  if (sleepTimer.mode === 'minutes') {
    const left = sleepTimer.remainingSec - realSec;
    sleepTimer = left <= 0 ? { mode: 'off', remainingSec: 0 } : { ...sleepTimer, remainingSec: left };
    if (left <= 0) isPlaying = false;
  }
  return {
    ...state,
    books: mapBook(state.books, book.id, (b) => ({ ...b, completed, position: { chapterIndex, sec } })),
    player: { ...state.player, isPlaying, sleepTimer },
    stats: { listenedSec: state.stats.listenedSec + realSec },
  };
}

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

    // ---------- Incremento 4: reprodução ----------
    case 'player/play': {
      const book = loadedBook(state);
      if (!book || book.status !== 'ready') return state;
      // livro concluído: "play" recomeça do início
      const books = book.completed
        ? mapBook(state.books, book.id, (b) => ({ ...b, completed: false, position: { chapterIndex: 0, sec: 0 } }))
        : state.books;
      return { ...state, books, player: { ...state.player, isPlaying: true } };
    }

    case 'player/pause':
      return state.player.isPlaying ? { ...state, player: { ...state.player, isPlaying: false } } : state;

    case 'player/tick':
      return tick(state, action.realSec);

    case 'player/seek':
      return withLoaded(state, (b) => ({
        ...b,
        completed: false,
        position: { ...b.position, sec: clampSec(action.sec, b.chapters[b.position.chapterIndex]?.durationSec ?? 0) },
      }));

    case 'player/skip':
      return withLoaded(state, (b) => ({ ...b, completed: false, position: skip(b, action.deltaSec) }));

    case 'player/chapter':
      return withLoaded(state, (b) =>
        action.index >= 0 && action.index < b.chapters.length
          ? { ...b, completed: false, position: { chapterIndex: action.index, sec: 0 } }
          : b,
      );

    case 'player/setSpeed':
      return withLoaded(state, (b) => ({ ...b, speed: action.speed }));

    case 'player/sleep':
      return {
        ...state,
        player: {
          ...state.player,
          sleepTimer:
            action.mode === 'minutes'
              ? {
                  mode: 'minutes',
                  remainingSec: Math.max(60, Math.round((action.minutes ?? 15) * 60)),
                  chosenMin: action.minutes ?? 15,
                }
              : { mode: action.mode, remainingSec: 0 },
        },
      };

    case 'player/checkpoint':
      return state;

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
        // Revisão do Inc. 4 (I2): trocar de livro pausa e desliga o timer do livro anterior
        player:
          state.player.bookId === book.id
            ? state.player
            : { ...state.player, bookId: book.id, isPlaying: false, sleepTimer: { mode: 'off', remainingSec: 0 } },
      };
    }

    default:
      return state;
  }
}
