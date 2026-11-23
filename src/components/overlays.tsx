/* =============================================================
   Overlays reutilizáveis: BottomSheet, ConfirmDialog e Toast.

   Detalhes que fazem parecer app de verdade:
   - animação de entrada E de saída (mantemos o elemento montado
     até a animação terminar);
   - "voltar" (Esc) fecha o overlay antes de sair da tela;
   - o foco do teclado vai para dentro do overlay e volta depois;
   - sheet pode ser fechado arrastando a alça para baixo.
   O confirm() nativo do navegador é bloqueado na página publicada,
   por isso o diálogo é nosso.
   ============================================================= */

import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import type { PointerEvent, ReactNode } from 'react';
import { CircleAlert, CircleCheck, Info } from 'lucide-react';
import { useNav } from '../navigation/NavProvider';
import { OverlayPortal } from './OverlayRoot';
import { Button } from './controls';
import './overlays.css';

const EXIT_MS = 220;

/** Controla montagem/desmontagem com animação + registro no "voltar". */
function useOverlayLifecycle(open: boolean, onClose: () => void) {
  const [mounted, setMounted] = useState(open);
  const [closing, setClosing] = useState(false);
  const { registerOverlay } = useNav();
  const panelRef = useRef<HTMLDivElement>(null);

  // Ajuste de estado durante a renderização (padrão recomendado pelo React):
  // abriu → monta na hora; fechou → marca "saindo" para tocar a animação.
  const [prevOpen, setPrevOpen] = useState(open);
  if (open !== prevOpen) {
    setPrevOpen(open);
    if (open) {
      setMounted(true);
      setClosing(false);
    } else if (mounted) {
      setClosing(true);
    }
  }

  useEffect(() => {
    if (!closing) return;
    const t = window.setTimeout(() => {
      setMounted(false);
      setClosing(false);
    }, EXIT_MS);
    return () => window.clearTimeout(t);
  }, [closing]);

  // Enquanto aberto, o "voltar" fecha este overlay primeiro
  useEffect(() => {
    if (!open) return;
    return registerOverlay(onClose);
  }, [open, onClose, registerOverlay]);

  // Foco: entra no painel ao abrir, volta ao botão de origem ao fechar
  useEffect(() => {
    if (!open) return;
    const previous = document.activeElement as HTMLElement | null;
    const t = window.setTimeout(() => panelRef.current?.focus(), 30);
    return () => {
      window.clearTimeout(t);
      previous?.focus?.();
    };
  }, [open]);

  return { mounted, closing, panelRef };
}

/* ---------------- BottomSheet ---------------- */
interface SheetProps {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  children: ReactNode;
  footer?: ReactNode;
}

export function BottomSheet({ open, onClose, title, description, children, footer }: SheetProps) {
  const { mounted, closing, panelRef } = useOverlayLifecycle(open, onClose);
  const [dragY, setDragY] = useState(0);
  const startY = useRef<number | null>(null);

  if (!mounted) return null;

  const onHandleDown = (e: PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    startY.current = e.clientY;
  };
  const onHandleMove = (e: PointerEvent<HTMLDivElement>) => {
    if (startY.current !== null) setDragY(Math.max(0, e.clientY - startY.current));
  };
  const onHandleUp = () => {
    if (dragY > 90) onClose();
    startY.current = null;
    setDragY(0);
  };

  return (
    <OverlayPortal>
      <div className={`sheet-layer ${closing ? 'is-closing' : ''}`}>
        <div className="scrim" onClick={onClose} />
        <div
          ref={panelRef}
          className="sheet"
          role="dialog"
          aria-modal="true"
          aria-label={title}
          tabIndex={-1}
          style={dragY ? { transform: `translateY(${dragY}px)`, transition: 'none' } : undefined}
        >
          <div
            className="sheet__handle"
            onPointerDown={onHandleDown}
            onPointerMove={onHandleMove}
            onPointerUp={onHandleUp}
            onPointerCancel={onHandleUp}
            aria-hidden="true"
          >
            <span />
          </div>
          <header className="sheet__header">
            <h2 className="t-headline">{title}</h2>
            {description && <p className="t-caption c-2">{description}</p>}
          </header>
          <div className="sheet__body">{children}</div>
          {footer && <footer className="sheet__footer">{footer}</footer>}
        </div>
      </div>
    </OverlayPortal>
  );
}

/* ---------------- ConfirmDialog ---------------- */
interface ConfirmProps {
  open: boolean;
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
  tone?: 'danger' | 'primary';
  onConfirm: () => void;
  onCancel: () => void;
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel,
  cancelLabel = 'Cancelar',
  tone = 'primary',
  onConfirm,
  onCancel,
}: ConfirmProps) {
  const { mounted, closing, panelRef } = useOverlayLifecycle(open, onCancel);
  if (!mounted) return null;
  return (
    <OverlayPortal>
      <div className={`dialog-layer ${closing ? 'is-closing' : ''}`}>
        <div className="scrim" onClick={onCancel} />
        <div
          ref={panelRef}
          className="dialog"
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="dialog-title"
          aria-describedby="dialog-msg"
          tabIndex={-1}
        >
          <h2 id="dialog-title" className="t-headline">
            {title}
          </h2>
          <p id="dialog-msg" className="t-body c-2">
            {message}
          </p>
          <div className="dialog__actions">
            <Button variant="ghost" onClick={onCancel}>
              {cancelLabel}
            </Button>
            <Button variant={tone === 'danger' ? 'danger' : 'primary'} onClick={onConfirm}>
              {confirmLabel}
            </Button>
          </div>
        </div>
      </div>
    </OverlayPortal>
  );
}

/* ---------------- Toast ---------------- */
type ToastTone = 'info' | 'success' | 'error';
interface ToastItem {
  id: number;
  message: string;
  tone: ToastTone;
}

const ToastContext = createContext<(message: string, tone?: ToastTone) => void>(() => {});

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<ToastItem | null>(null);
  const timer = useRef<number | undefined>(undefined);

  const show = useCallback((message: string, tone: ToastTone = 'info') => {
    window.clearTimeout(timer.current);
    setToast({ id: Date.now(), message, tone });
    timer.current = window.setTimeout(() => setToast(null), 2800);
  }, []);

  useEffect(() => () => window.clearTimeout(timer.current), []);

  const Icon = toast?.tone === 'success' ? CircleCheck : toast?.tone === 'error' ? CircleAlert : Info;
  return (
    <ToastContext.Provider value={show}>
      {children}
      <OverlayPortal>
        <div className="toast-region" role="status" aria-live="polite">
          {toast && (
            <div key={toast.id} className={`toast toast--${toast.tone}`}>
              <Icon size={18} />
              <span>{toast.message}</span>
            </div>
          )}
        </div>
      </OverlayPortal>
    </ToastContext.Provider>
  );
}

/** Uso: const toast = useToast(); toast('Salvo!', 'success') */
export const useToast = () => useContext(ToastContext);
