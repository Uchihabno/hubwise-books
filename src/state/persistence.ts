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
import { toBooks, toPrefs } from './validate';

export const STORAGE_KEY = 'hwb:v1';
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

/**
 * Lê com validação (Incremento 1.1 — B1).
 * - JSON quebrado ou versão desconhecida → null (app começa do zero).
 * - Versão conhecida → cada parte é conferida em validate.ts; o que
 *   estiver errado é descartado ou volta ao padrão, sem derrubar o app.
 */
export function deserialize(raw: string | null): AppState | null {
  if (!raw) return null;
  let data: unknown;
  try {
    data = JSON.parse(raw);
  } catch {
    return null;
  }
  if (typeof data !== 'object' || data === null) return null;
  const d = data as Record<string, unknown>;

  // Ponto de migração: quando o formato mudar para a versão 2,
  // um "case 1" converterá o dado antigo em vez de descartá-lo.
  switch (d.version) {
    case 1:
      break;
    default:
      return null;
  }

  const books = toBooks(d.books);
  const player = (typeof d.player === 'object' && d.player !== null ? d.player : {}) as Record<string, unknown>;
  const stats = (typeof d.stats === 'object' && d.stats !== null ? d.stats : {}) as Record<string, unknown>;
  // só livro com narração pronta pode estar no player (revisão do Inc. 4, M4)
  const bookId =
    typeof player.bookId === 'string' && books.some((b) => b.id === player.bookId && b.status === 'ready') ? player.bookId : null;

  return {
    version: 1,
    onboardingDone: d.onboardingDone === true,
    books,
    prefs: toPrefs(d.prefs),
    player: { bookId, isPlaying: false, sleepTimer: { mode: 'off', remainingSec: 0 } },
    stats: { listenedSec: typeof stats.listenedSec === 'number' && stats.listenedSec >= 0 ? stats.listenedSec : 0 },
  };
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
