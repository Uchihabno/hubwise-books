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

import { createContext, useCallback, useContext, useEffect, useId, useRef, useState } from 'react';
import type { KeyboardEvent, PointerEvent, ReactNode } from 'react';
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

  // Enquanto aberto, o "voltar" fecha este overlay primeiro.
  // 1.1 (I2): registramos UMA vez por abertura. Guardamos a função de
  // fechar numa ref, então um redesenho da tela não muda a ordem da
  // fila — o overlay aberto por último continua sendo o primeiro a fechar.
  const closeRef = useRef(onClose);
  useEffect(() => {
    closeRef.current = onClose;
  });
  useEffect(() => {
    if (!open) return;
    return registerOverlay(() => closeRef.current());
  }, [open, registerOverlay]);

  // 1.1 (I1): enquanto houver overlay aberto, a tela de trás fica
  // "inerte" — não recebe foco nem toque (leitores de tela também a ignoram).
  useEffect(() => {
    if (!open) return;
    const behind = document.querySelector<HTMLElement>('.screen__content');
    if (!behind) return;
    const count = Number(behind.dataset.overlays ?? 0) + 1;
    behind.dataset.overlays = String(count);
    behind.inert = true;
    return () => {
      const left = Number(behind.dataset.overlays ?? 1) - 1;
      behind.dataset.overlays = String(left);
      if (left <= 0) behind.inert = false;
    };
  }, [open]);

  // Foco: entra no painel ao abrir, volta ao botão de origem ao fechar
  useEffect(() => {
    if (!open) return;
    const previous = document.activeElement as HTMLElement | null;
    const t = window.setTimeout(() => panelRef.current?.focus(), 30);
    return () => {
      window.clearTimeout(t);
      // Revisão do Inc. 2 (achado 6): se o botão de origem sumiu (ex.: o livro
      // foi removido), o foco vai para o título da tela em vez de se perder.
      window.setTimeout(() => {
        if (previous?.isConnected) return previous.focus();
        const title = document.querySelector<HTMLElement>('.screen__content h1');
        if (title) {
          title.tabIndex = -1;
          title.focus();
        }
      }, 0);
    };
  }, [open]);

  return { mounted, closing, panelRef, trapFocus };
}

/** 1.1 (I1): Tab e Shift+Tab circulam só dentro do painel. */
function trapFocus(e: KeyboardEvent<HTMLDivElement>) {
  if (e.key !== 'Tab') return;
  const items = Array.from(
    e.currentTarget.querySelectorAll<HTMLElement>(
      'button:not([disabled]), [href], input:not([disabled]), [tabindex]:not([tabindex="-1"])',
    ),
  );
  if (items.length === 0) {
    e.preventDefault();
    return;
  }
  const first = items[0];
  const last = items[items.length - 1];
  const active = document.activeElement;
  if (e.shiftKey && (active === first || active === e.currentTarget)) {
    e.preventDefault();
    last.focus();
  } else if (!e.shiftKey && active === last) {
    e.preventDefault();
    first.focus();
  }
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
  const { mounted, closing, panelRef, trapFocus } = useOverlayLifecycle(open, onClose);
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
          onKeyDown={trapFocus}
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
  const { mounted, closing, panelRef, trapFocus } = useOverlayLifecycle(open, onCancel);
  // 1.1 (M7): ids únicos, para dois diálogos montados não se confundirem
  const titleId = useId();
  const msgId = useId();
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
          aria-labelledby={titleId}
          aria-describedby={msgId}
          tabIndex={-1}
          onKeyDown={trapFocus}
        >
          <h2 id={titleId} className="t-headline">
            {title}
          </h2>
          <p id={msgId} className="t-body c-2">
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

  // 1.1 (UX): ao mudar de tela, o aviso antigo some. Um aviso criado
  // junto com a navegação (menos de 300 ms antes) continua visível.
  const { tab, stack } = useNav();
  useEffect(() => {
    setToast((t) => (t && Date.now() - t.id > 300 ? null : t));
  }, [tab, stack.length]);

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
