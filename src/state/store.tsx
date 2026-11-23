/* =============================================================
   Store global: um único estado para o app inteiro.

   Como funciona (fluxo de dados em uma direção só):
     Tela → dispatch(ação) → reducer → novo estado → Tela redesenha
                                 ↘ persistência decide se grava

   No Android: StoreProvider ≈ ViewModel com StateFlow;
   useAppState() ≈ collectAsState() dentro de um Composable.
   ============================================================= */

import { createContext, useCallback, useContext, useMemo, useReducer, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import type { AppState } from '../types';
import { PERSIST_POLICY, strongest } from './actions';
import type { Action, PersistPolicy } from './actions';
import { reducer } from './reducer';
import { createInitialState } from './initialState';
import { createSafeStorage, deserialize, usePersistence } from './persistence';

interface StoreValue {
  state: AppState;
  dispatch: (action: Action) => void;
  storageAvailable: boolean;
}

const StoreContext = createContext<StoreValue | null>(null);

export function StoreProvider({ children }: { children: ReactNode }) {
  // useState(() => …) roda só uma vez: testa o armazenamento na abertura
  const [storage] = useState(createSafeStorage);
  const [state, rawDispatch] = useReducer(
    reducer,
    undefined,
    () => deserialize(storage.read()) ?? createInitialState(),
  );

  const pendingRef = useRef<PersistPolicy>('none');
  const dispatch = useCallback((action: Action) => {
    pendingRef.current = strongest(pendingRef.current, PERSIST_POLICY[action.type]);
    rawDispatch(action);
  }, []);

  usePersistence(state, pendingRef, storage);

  const value = useMemo(
    () => ({ state, dispatch, storageAvailable: storage.available }),
    [state, dispatch, storage.available],
  );
  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>;
}

export function useStore(): StoreValue {
  const ctx = useContext(StoreContext);
  if (!ctx) throw new Error('useStore precisa estar dentro de <StoreProvider>');
  return ctx;
}

/** Atalhos de leitura usados pelas telas */
export const useAppState = () => useStore().state;
export const useDispatch = () => useStore().dispatch;
