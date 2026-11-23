/* Marca HubWise Books: livro aberto + ondas sonoras saindo dele.
   O traço das páginas se transforma nas ondas — a ideia de
   "leitura que vira som" num só símbolo. */

import './Logo.css';

export function LogoMark({ size = 72, animated = false }: { size?: number; animated?: boolean }) {
  return (
    <svg
      className={`logomark ${animated ? 'is-animated' : ''}`}
      width={size}
      height={size}
      viewBox="0 0 72 72"
      fill="none"
      aria-hidden="true"
    >
      <rect width="72" height="72" rx="20" fill="var(--primary-fill)" />
      {/* livro aberto */}
      <path
        className="logomark__book"
        d="M14 46c7-3 15-3 22 1 7-4 15-4 22-1V26c-7-3-15-3-22 1-7-4-15-4-22-1v20Z"
        stroke="#fff"
        strokeWidth="2.6"
        strokeLinejoin="round"
      />
      <path d="M36 27v20" stroke="#fff" strokeWidth="2.6" strokeLinecap="round" />
      {/* ondas sonoras */}
      <g stroke="#fff" strokeLinecap="round" strokeWidth="2.6">
        <path className="logomark__wave w1" d="M30 19v-3" />
        <path className="logomark__wave w2" d="M36 20v-7" />
        <path className="logomark__wave w3" d="M42 19v-3" />
      </g>
    </svg>
  );
}

export function Wordmark({ size = 26 }: { size?: number }) {
  return (
    <span className="wordmark" style={{ fontSize: size }}>
      HubWise <strong>Books</strong>
    </span>
  );
}
