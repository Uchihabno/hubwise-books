import { DEMO_BOOKS } from '../data/demoBooks';
import type { AppState, Prefs } from '../types';

export const DEFAULT_PREFS: Prefs = {
  theme: 'dark',
  defaultVoice: 'santa',
  defaultSpeed: 1,
  language: 'pt-BR',
  pauseBetweenChapters: true,
  readingBreak: 'off',
  narrationStyle: 'natural',
  libraryView: 'grid',
  librarySort: 'recent',
  libraryFilter: 'all',
};

/** Estado de uma "primeira utilização": biblioteca demo + onboarding pendente. */
export function createInitialState(): AppState {
  return {
    version: 1,
    onboardingDone: false,
    // structuredClone: cópia profunda, para nunca alterar os dados originais
    books: structuredClone(DEMO_BOOKS),
    prefs: { ...DEFAULT_PREFS },
    player: { bookId: null, isPlaying: false, sleepTimer: { mode: 'off', remainingSec: 0 } },
    stats: { listenedSec: 4 * 3600 + 12 * 60 }, // horas já "ouvidas" na demo
  };
}
