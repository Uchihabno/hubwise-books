/* TELA 01 — Splash.
   Marca + slogan institucional, entrada discreta e saída automática
   em ~2,4 s. Um toque pula a espera (ninguém gosta de esperar). */

import { useEffect } from 'react';
import { LogoMark, Wordmark } from '../components/Logo';
import './Splash.css';

const SPLASH_MS = 2400;

export function Splash({ onDone }: { onDone: () => void }) {
  useEffect(() => {
    const t = window.setTimeout(onDone, SPLASH_MS);
    return () => window.clearTimeout(t);
  }, [onDone]);

  return (
    <button type="button" className="splash" onClick={onDone} aria-label="HubWise Books. Toque para continuar">
      <div className="splash__brand">
        <div className="splash__mark">
          <LogoMark size={92} animated />
        </div>
        <Wordmark size={28} />
        <p className="splash__slogan t-body c-2">Conhecimento que acompanha você.</p>
      </div>
      <div className="splash__loader" aria-hidden="true">
        <span />
      </div>
    </button>
  );
}
