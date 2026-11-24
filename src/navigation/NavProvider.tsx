/* =============================================================
   Navegação do app (sem biblioteca externa).

   Modelo igual ao de apps Android:
   - 4 abas na barra inferior (cada uma é uma "raiz");
   - telas de fluxo/detalhe são EMPILHADAS por cima da aba;
   - "voltar" desempilha. Na raiz, voltar não faz nada.

   Por que não React Router? A página publicada só aceita âncoras
   simples na URL, e o modelo de pilha é o mesmo do Navigation
   Compose que será usado no Android — o aprendizado se aproveita.
   ============================================================= */

import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';

export type TabId = 'home' | 'library' | 'player' | 'profile';

/** Telas empilháveis. As marcadas "Inc. N" são criadas nos próximos incrementos. */
export type Route =
  | { name: 'components' } // Guia de componentes (validação do Inc. 1)
  | { name: 'import' } // Inc. 3
  | { name: 'processing'; fileId: string } // Inc. 3
  | { name: 'narration'; bookId: string } // Inc. 3
  | { name: 'details'; bookId: string }; // Inc. 2

/** Rotas que mantêm a barra inferior visível (as demais são fluxos em tela cheia). */
export const ROUTES_WITH_NAV: Route['name'][] = ['details'];

interface NavValue {
  tab: TabId;
  stack: Route[];
  current: Route | null;
  setTab: (tab: TabId) => void;
  push: (route: Route) => void;
  replace: (route: Route) => void;
  back: () => void;
  /** sai da tela atual sem passar pelos overlays (ex.: depois de remover o livro aberto) */
  pop: () => void;
  /** Overlays (sheets/diálogos) avisam que estão abertos para o "voltar" fechá-los primeiro. */
  registerOverlay: (close: () => void) => () => void;
}

const NavContext = createContext<NavValue | null>(null);

export function NavProvider({ children }: { children: ReactNode }) {
  const [tab, setTabState] = useState<TabId>('home');
  const [stack, setStack] = useState<Route[]>([]);
  const overlays = useRef<Array<() => void>>([]);

  const setTab = useCallback((next: TabId) => {
    setTabState(next);
    setStack([]); // trocar de aba volta à raiz dela
  }, []);
  const push = useCallback((route: Route) => setStack((s) => [...s, route]), []);
  const replace = useCallback((route: Route) => setStack((s) => [...s.slice(0, -1), route]), []);

  const pop = useCallback(() => setStack((s) => s.slice(0, -1)), []);

  const back = useCallback(() => {
    // 1º fecha o overlay do topo; 2º desempilha uma tela
    const closeTop = overlays.current[overlays.current.length - 1];
    if (closeTop) return closeTop();
    setStack((s) => s.slice(0, -1));
  }, []);

  const registerOverlay = useCallback((close: () => void) => {
    overlays.current.push(close);
    return () => {
      overlays.current = overlays.current.filter((c) => c !== close);
    };
  }, []);

  // Esc no teclado = botão "voltar" do Android
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') back();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [back]);

  const value = useMemo<NavValue>(
    () => ({ tab, stack, current: stack[stack.length - 1] ?? null, setTab, push, replace, back, pop, registerOverlay }),
    [tab, stack, setTab, push, replace, back, pop, registerOverlay],
  );
  return <NavContext.Provider value={value}>{children}</NavContext.Provider>;
}

export function useNav(): NavValue {
  const ctx = useContext(NavContext);
  if (!ctx) throw new Error('useNav precisa estar dentro de <NavProvider>');
  return ctx;
}
