/* Camada de overlays (sheets, diálogos, toasts) DENTRO da tela do
   celular. Usamos um "portal" do React para renderizar o overlay
   nesse ponto, mesmo que ele seja declarado dentro de uma tela. */

import { createContext, useContext } from 'react';
import { createPortal } from 'react-dom';
import type { ReactNode } from 'react';

export const OverlayRootContext = createContext<HTMLElement | null>(null);

export function OverlayPortal({ children }: { children: ReactNode }) {
  const root = useContext(OverlayRootContext);
  return root ? createPortal(children, root) : null;
}
