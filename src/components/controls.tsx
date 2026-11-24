/* =============================================================
   Controles básicos reutilizáveis: Button, IconButton, Chip,
   Toggle, SegmentedControl e TextField. Todos com alvo de toque ≥ 44 px,
   foco visível e semântica acessível (role/aria).
   ============================================================= */

import { useId, useRef } from 'react';
import type { ButtonHTMLAttributes, ReactNode, Ref } from 'react';
import { LoaderCircle, X } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import './controls.css';

/* ---------------- Button ---------------- */
type ButtonVariant = 'primary' | 'secondary' | 'tonal' | 'ghost' | 'danger';
interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: 'sm' | 'md' | 'lg';
  icon?: LucideIcon;
  iconRight?: LucideIcon;
  block?: boolean;
  loading?: boolean;
  /** React 19: ref é uma prop comum e chega ao <button> pelo ...rest */
  ref?: Ref<HTMLButtonElement>;
}

export function Button({
  variant = 'primary',
  size = 'md',
  icon: Icon,
  iconRight: IconRight,
  block,
  loading,
  disabled,
  className = '',
  children,
  ...rest
}: ButtonProps) {
  const iconSize = size === 'sm' ? 16 : 18;
  return (
    <button
      type="button"
      className={`btn btn--${variant} btn--${size} ${block ? 'btn--block' : ''} ${className}`}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...rest}
    >
      {loading ? <LoaderCircle size={iconSize} className="spin" /> : Icon && <Icon size={iconSize} />}
      <span>{children}</span>
      {IconRight && !loading && <IconRight size={iconSize} />}
    </button>
  );
}

/* ---------------- IconButton ---------------- */
interface IconButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  icon: LucideIcon;
  /** obrigatório: é o que o leitor de tela anuncia */
  label: string;
  variant?: 'plain' | 'tonal' | 'filled';
  size?: number;
  active?: boolean;
}

export function IconButton({
  icon: Icon,
  label,
  variant = 'plain',
  size = 22,
  active,
  className = '',
  ...rest
}: IconButtonProps) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className={`iconbtn iconbtn--${variant} ${active ? 'is-active' : ''} ${className}`}
      {...rest}
    >
      <Icon size={size} />
    </button>
  );
}

/* ---------------- Chip ---------------- */
interface ChipProps {
  selected?: boolean;
  onClick?: () => void;
  icon?: LucideIcon;
  children: ReactNode;
}

export function Chip({ selected, onClick, icon: Icon, children }: ChipProps) {
  return (
    <button type="button" className={`chip ${selected ? 'is-selected' : ''}`} aria-pressed={selected} onClick={onClick}>
      {Icon && <Icon size={15} />}
      {children}
    </button>
  );
}

/* ---------------- Toggle (switch) ---------------- */
interface ToggleProps {
  checked: boolean;
  onChange: (next: boolean) => void;
  label: string;
  description?: string;
  icon?: LucideIcon;
}

export function Toggle({ checked, onChange, label, description, icon: Icon }: ToggleProps) {
  return (
    <button type="button" role="switch" aria-checked={checked} className="toggle-row" onClick={() => onChange(!checked)}>
      {Icon && (
        <span className="toggle-row__icon">
          <Icon size={20} />
        </span>
      )}
      <span className="toggle-row__text">
        <span className="t-label">{label}</span>
        {description && <span className="t-caption c-2">{description}</span>}
      </span>
      <span className={`switch ${checked ? 'is-on' : ''}`} aria-hidden="true">
        <span className="switch__thumb" />
      </span>
    </button>
  );
}

/* ---------------- SegmentedControl ---------------- */
interface SegmentOption<T extends string> {
  value: T;
  label: string;
  icon?: LucideIcon;
}
interface SegmentedProps<T extends string> {
  options: SegmentOption<T>[];
  value: T;
  onChange: (value: T) => void;
  ariaLabel: string;
}

export function SegmentedControl<T extends string>({ options, value, onChange, ariaLabel }: SegmentedProps<T>) {
  return (
    <div className="segmented" role="radiogroup" aria-label={ariaLabel}>
      {options.map(({ value: v, label, icon: Icon }) => (
        <button
          key={v}
          type="button"
          role="radio"
          aria-checked={v === value}
          className={`segmented__item ${v === value ? 'is-active' : ''}`}
          onClick={() => onChange(v)}
        >
          {Icon && <Icon size={16} />}
          {label}
        </button>
      ))}
    </div>
  );
}

/* ---------------- TextField (Incremento 2) ----------------
   Campo de texto com rótulo, ícone opcional, botão de limpar e
   mensagem de erro. No Android: OutlinedTextField do Material 3. */
interface TextFieldProps {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  icon?: LucideIcon;
  /** esconde o rótulo visualmente (continua para leitores de tela) */
  hideLabel?: boolean;
  error?: string;
  type?: 'text' | 'search';
  maxLength?: number;
  autoFocus?: boolean;
  /** texto do botão de limpar para leitores de tela (padrão: "Limpar <rótulo>") */
  clearLabel?: string;
}

export function TextField({
  label,
  value,
  onChange,
  placeholder,
  icon: Icon,
  hideLabel,
  error,
  type = 'text',
  maxLength = 120,
  autoFocus,
  clearLabel,
}: TextFieldProps) {
  const id = useId();
  const inputRef = useRef<HTMLInputElement>(null);
  return (
    <div className={`field ${error ? 'has-error' : ''}`}>
      <label htmlFor={id} className={hideLabel ? 'sr-only' : 't-label field__label'}>
        {label}
      </label>
      <div className="field__box">
        {Icon && <Icon size={18} className="field__icon" aria-hidden="true" />}
        <input
          ref={inputRef}
          id={id}
          className="field__input"
          type={type}
          value={value}
          placeholder={placeholder}
          maxLength={maxLength}
          autoFocus={autoFocus}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? `${id}-err` : undefined}
          onChange={(e) => onChange(e.target.value)}
        />
        {value && (
          <button type="button" className="field__clear" aria-label={clearLabel ?? `Limpar ${label.toLowerCase()}`}
            onClick={() => {
              onChange('');
              inputRef.current?.focus(); // o botão some; o foco volta para o campo
            }}
          >
            <X size={16} />
          </button>
        )}
      </div>
      {error && (
        <p id={`${id}-err`} className="t-caption field__error">
          {error}
        </p>
      )}
    </div>
  );
}
