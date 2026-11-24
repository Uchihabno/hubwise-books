/* =============================================================
   Capa ilustrativa gerada por código.
   Cada livro tem uma cor (matiz) e um motivo gráfico. Isso evita
   usar capas de editoras (que têm direitos) e garante uma estante
   com visual consistente. No app real, a capa extraída do EPUB/PDF
   substituirá esta quando existir.
   ============================================================= */

import type { CoverArt } from '../types';
import './Cover.css';

interface Props {
  title: string;
  author: string;
  art: CoverArt;
  /** largura em px — a altura segue a proporção 2:3 */
  width?: number;
  /** capas pequenas escondem o texto (o título aparece fora) */
  showText?: boolean;
  /** capa só ilustrativa (ex.: dentro de um botão que já diz o título): leitores de tela a ignoram */
  decorative?: boolean;
}

function Motif({ motif, hue }: CoverArt) {
  const ink = `hsl(${hue} 70% 78% / 0.55)`;
  const soft = `hsl(${hue} 60% 70% / 0.18)`;
  switch (motif) {
    case 'arcs':
      return (
        <g fill="none" stroke={ink} strokeWidth="1.2">
          {[18, 30, 42, 54, 66].map((r) => (
            <circle key={r} cx="100" cy="150" r={r} />
          ))}
          <circle cx="100" cy="150" r="10" fill={ink} stroke="none" />
        </g>
      );
    case 'lines':
      return (
        <g stroke={ink} strokeWidth="1.2">
          {Array.from({ length: 9 }, (_, i) => (
            <line key={i} x1="-10" y1={80 + i * 14} x2="110" y2={30 + i * 14} />
          ))}
          <rect x="62" y="118" width="26" height="26" fill={soft} stroke={ink} />
        </g>
      );
    case 'sun':
      return (
        <g>
          <circle cx="50" cy="104" r="34" fill={soft} />
          <circle cx="50" cy="104" r="20" fill={ink} />
          <path d="M0 132 Q25 120 50 132 T100 132 V150 H0Z" fill={soft} />
        </g>
      );
    case 'waves':
      return (
        <g fill="none" stroke={ink} strokeWidth="1.3" strokeLinecap="round">
          {[96, 108, 120, 132].map((y, i) => (
            <path key={y} d={`M-5 ${y} Q20 ${y - 10 - i * 2} 45 ${y} T95 ${y} T145 ${y}`} />
          ))}
        </g>
      );
  }
}

export function Cover({ title, author, art, width = 120, showText = true, decorative = false }: Props) {
  const height = Math.round(width * 1.5);
  const big = width >= 110;
  return (
    <div
      className="cover"
      style={{
        width,
        height,
        background: `hsl(${art.hue} 36% 24%)`,
        borderRadius: width < 70 ? 6 : 10,
      }}
      {...(decorative ? { 'aria-hidden': true } : { role: 'img', 'aria-label': `Capa de ${title}, de ${author}` })}
    >
      <svg className="cover__art" viewBox="0 0 100 150" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
        <Motif {...art} />
      </svg>
      {showText && (
        <div className="cover__text" style={{ padding: big ? '12% 10%' : '9% 9%' }}>
          <span className="cover__author" style={{ fontSize: Math.max(7, width * 0.062) }}>
            {author}
          </span>
          <span className="cover__title" style={{ fontSize: Math.max(10, width * 0.115) }}>
            {title}
          </span>
        </div>
      )}
      <span className="cover__spine" aria-hidden="true" />
    </div>
  );
}
