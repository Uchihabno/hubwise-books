/* =============================================================
   Persistência local resiliente.

   Regras (pedidas na aprovação do Incremento 1):
   1. Nunca quebrar o app se o localStorage não existir, estiver
      bloqueado (navegação privada, iframe restrito) ou cheio.
   2. Não gravar em excesso: só quando uma ação relevante pede,
      agrupando mudanças seguidas (debounce), e só se o conteúdo
      realmente mudou.
   3. Gravar o que estiver pendente quando a página for fechada
      ou ficar em segundo plano.

   No Android isso vira DataStore (preferências) + Room (livros).
   ============================================================= */

import { useCallback, useEffect, useRef, useState } from 'react';
import type { MutableRefObject } from 'react';
import type { AppState } from '../types';
import type { PersistPolicy } from './actions';
import { DEFAULT_PREFS } from './initialState';

const STORAGE_KEY = 'hwb:v1';
const DEBOUNCE_MS = 700;

export interface SafeStorage {
  /** false quando o navegador não deixa salvar — o app segue funcionando em memória */
  available: boolean;
  read(): string | null;
  write(value: string): boolean;
}

export function createSafeStorage(): SafeStorage {
  let ls: Storage | null = null;
  try {
    ls = window.localStorage;
    const probe = '__hwb_probe__';
    ls.setItem(probe, '1');
    ls.removeItem(probe);
  } catch {
    ls = null; // indisponível: seguimos só com a memória
  }

  return {
    available: ls !== null,
    read() {
      try {
        return ls?.getItem(STORAGE_KEY) ?? null;
      } catch {
        return null;
      }
    },
    write(value) {
      if (!ls) return false;
      try {
        ls.setItem(STORAGE_KEY, value);
        return true;
      } catch {
        return false; // ex.: cota excedida — ignoramos sem travar a UI
      }
    },
  };
}

/** Só o que vale a pena guardar. Estado "ao vivo" do player volta pausado. */
export function serialize(state: AppState): string {
  const toSave: AppState = {
    ...state,
    player: { ...state.player, isPlaying: false, sleepTimer: { mode: 'off', remainingSec: 0 } },
  };
  return JSON.stringify(toSave);
}

/** Lê com validação: dado corrompido ou de outra versão é descartado. */
export function deserialize(raw: string | null): AppState | null {
  if (!raw) return null;
  try {
    const data = JSON.parse(raw) as Partial<AppState>;
    if (data.version !== 1 || !Array.isArray(data.books) || typeof data.onboardingDone !== 'boolean') return null;
    return {
      version: 1,
      onboardingDone: data.onboardingDone,
      books: data.books,
      prefs: { ...DEFAULT_PREFS, ...data.prefs }, // novas preferências ganham valor padrão
      player: {
        bookId: data.player?.bookId ?? null,
        isPlaying: false,
        sleepTimer: { mode: 'off', remainingSec: 0 },
      },
      stats: { listenedSec: data.stats?.listenedSec ?? 0 },
    };
  } catch {
    return null;
  }
}

/**
 * Hook que observa o estado e grava conforme a política pendente.
 * `pendingRef` é preenchido pelo dispatch do store (ver store.tsx).
 */
export function usePersistence(
  state: AppState,
  pendingRef: MutableRefObject<PersistPolicy>,
  storage: SafeStorage,
) {
  const latest = useRef(state);
  // O estado carregado na abertura já conta como "salvo"
  const [initialSnapshot] = useState(() => serialize(state));
  const lastSaved = useRef(initialSnapshot);
  const timer = useRef<number | undefined>(undefined);

  const flush = useCallback(() => {
    window.clearTimeout(timer.current);
    timer.current = undefined;
    if (!storage.available) return;
    const next = serialize(latest.current);
    if (next === lastSaved.current) return; // nada mudou: não grava
    if (storage.write(next)) lastSaved.current = next;
  }, [storage]);

  // Reage a cada novo estado conforme a ação que o gerou
  useEffect(() => {
    latest.current = state;
    const policy = pendingRef.current;
    pendingRef.current = 'none';
    if (policy === 'immediate') flush();
    else if (policy === 'debounced') {
      window.clearTimeout(timer.current);
      timer.current = window.setTimeout(flush, DEBOUNCE_MS);
    }
  }, [state, flush, pendingRef]);

  // Garante a gravação pendente ao sair ou minimizar
  useEffect(() => {
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') flush();
    };
    document.addEventListener('visibilitychange', onVisibility);
    window.addEventListener('pagehide', flush);
    return () => {
      document.removeEventListener('visibilitychange', onVisibility);
      window.removeEventListener('pagehide', flush);
    };
  }, [flush]);
}
