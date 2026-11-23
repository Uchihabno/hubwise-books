/* Ilustrações próprias do onboarding (SVG + tokens de cor).
   Por serem vetoriais, ficam nítidas em qualquer tela e mudam de
   cor junto com o tema. */

export function ArtVoice() {
  const bars = [26, 44, 62, 80, 58, 70, 48, 34, 22];
  return (
    <svg viewBox="0 0 280 240" className="ob-art" aria-hidden="true">
      <circle cx="140" cy="128" r="100" className="ill-halo" />
      <g className="ill-bars">
        {bars.map((h, i) => (
          <rect key={i} x={86 + i * 12} y={132 - h} width="7" height={h} rx="3.5" style={{ animationDelay: `${i * 90}ms` }} />
        ))}
      </g>
      <path d="M58 148c28-10 56-8 82 6 26-14 54-16 82-6v56c-28-10-56-8-82 6-26-14-54-16-82-6Z" className="ill-surface" />
      <path d="M140 154v56" className="ill-line" />
      <path d="M74 166c18-5 36-4 52 3M74 180c18-5 36-4 52 3M154 169c16-7 34-8 52-3M154 183c16-7 34-8 52-3" className="ill-line ill-line--soft" />
      {[
        ['PDF', 26, 62],
        ['EPUB', 206, 50],
        ['TXT', 214, 108],
      ].map(([label, x, y]) => (
        <g key={label as string} transform={`translate(${x} ${y})`}>
          <g className="ill-float">
          <rect width={label === 'EPUB' ? 54 : 44} height="26" rx="13" className="ill-chip" />
          <text x={label === 'EPUB' ? 27 : 22} y="17.5" textAnchor="middle" className="ill-chip-text">
            {label}
          </text>
          </g>
        </g>
      ))}
    </svg>
  );
}

export function ArtPersonalize() {
  const rows = [62, 104, 146];
  return (
    <svg viewBox="0 0 280 240" className="ob-art" aria-hidden="true">
      <circle cx="140" cy="122" r="100" className="ill-halo" />
      <rect x="48" y="38" width="184" height="152" rx="20" className="ill-surface" />
      {rows.map((y, i) => (
        <g key={y}>
          {i === 1 && <rect x="58" y={y - 17} width="164" height="34" rx="12" className="ill-selected" />}
          <circle cx="78" cy={y} r="11" className={i === 1 ? 'ill-accent' : 'ill-muted'} />
          <rect x="98" y={y - 7} width={i === 1 ? 70 : 58} height="6" rx="3" className={i === 1 ? 'ill-text' : 'ill-muted'} />
          <rect x="98" y={y + 3} width={i === 1 ? 50 : 40} height="5" rx="2.5" className="ill-muted" />
          {i === 1 && <path d={`M198 ${y}l5 5 10-10`} className="ill-check" />}
        </g>
      ))}
      <g className="ill-float">
        <rect x="148" y="170" width="96" height="40" rx="20" className="ill-pill" />
        <text x="196" y="195.5" textAnchor="middle" className="ill-pill-text">
          1.25x
        </text>
      </g>
      <g>
        <rect x="36" y="196" width="96" height="4" rx="2" className="ill-muted" />
        <rect x="36" y="196" width="58" height="4" rx="2" className="ill-accent" />
        <circle cx="94" cy="198" r="7" className="ill-text" />
      </g>
    </svg>
  );
}

export function ArtResume() {
  const r = 40;
  const c = 2 * Math.PI * r;
  return (
    <svg viewBox="0 0 280 240" className="ob-art" aria-hidden="true">
      <circle cx="140" cy="122" r="100" className="ill-halo" />
      <rect x="52" y="40" width="98" height="146" rx="10" className="ill-cover" />
      <path d="M52 40h10v146H52a10 10 0 0 1-10-10V50a10 10 0 0 1 10-10Z" className="ill-spine" />
      <rect x="66" y="58" width="56" height="5" rx="2.5" className="ill-cover-ink" />
      <rect x="66" y="70" width="40" height="8" rx="3" className="ill-cover-ink" />
      <circle cx="101" cy="140" r="22" className="ill-cover-ink ill-cover-ink--soft" />
      <path d="M128 40h14v30l-7-6-7 6Z" className="ill-accent ill-float" />
      <circle cx="202" cy="114" r={r} className="ill-ring-track" />
      <circle
        cx="202"
        cy="114"
        r={r}
        className="ill-ring"
        strokeDasharray={c}
        strokeDashoffset={c * 0.32}
        transform="rotate(-90 202 114)"
      />
      <path d="M195 101v26l21-13Z" className="ill-text" />
      <g className="ill-float">
        <rect x="150" y="174" width="104" height="32" rx="16" className="ill-chip" />
        <text x="202" y="194.5" textAnchor="middle" className="ill-chip-text">
          Cap. IV · 2:30
        </text>
      </g>
    </svg>
  );
}
