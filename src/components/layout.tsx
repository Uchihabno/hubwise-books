/* =============================================================
   Peças de estrutura de tela: TopBar, SectionHeader, EmptyState.
   ============================================================= */

import type { ReactNode } from 'react';
import { ArrowLeft } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { IconButton } from './controls';
import './layout.css';

/* ---------------- TopBar ---------------- */
interface TopBarProps {
  title?: string;
  onBack?: () => void;
  actions?: ReactNode;
  /** título grande à esquerda (telas raiz) em vez de centralizado */
  large?: boolean;
}

export function TopBar({ title, onBack, actions, large }: TopBarProps) {
  return (
    <header className={`topbar ${large ? 'topbar--large' : ''}`}>
      {onBack && <IconButton icon={ArrowLeft} label="Voltar" onClick={onBack} />}
      {title && <h1 className={large ? 't-title' : 't-headline topbar__title'}>{title}</h1>}
      <div className="topbar__actions">{actions}</div>
    </header>
  );
}

/* ---------------- SectionHeader ---------------- */
interface SectionHeaderProps {
  title: string;
  actionLabel?: string;
  onAction?: () => void;
}

export function SectionHeader({ title, actionLabel, onAction }: SectionHeaderProps) {
  return (
    <div className="section-header">
      <h2 className="t-headline">{title}</h2>
      {actionLabel && (
        <button type="button" className="section-header__action t-label" onClick={onAction}>
          {actionLabel}
        </button>
      )}
    </div>
  );
}

/* ---------------- EmptyState ---------------- */
interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  description: string;
  action?: ReactNode;
}

export function EmptyState({ icon: Icon, title, description, action }: EmptyStateProps) {
  return (
    <div className="empty">
      <span className="empty__icon">
        <Icon size={28} />
      </span>
      <h3 className="t-headline">{title}</h3>
      <p className="t-body c-2">{description}</p>
      {action}
    </div>
  );
}
