/* =============================================================
   Reducer: função pura (estado atual + ação) → novo estado.
   "Pura" = não acessa tela, rede nem armazenamento. Isso deixa a
   lógica previsível e testável, separada dos efeitos colaterais
   (salvar, tocar áudio), que ficam em hooks.
   ============================================================= */

import type { Action } from './actions';
import type { AppState } from '../types';
import { createInitialState } from './initialState';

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

    default:
      return state;
  }
}
