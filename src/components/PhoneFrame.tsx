/* =============================================================
   Moldura do celular Android.
   - Tela grande (computador): desenha o aparelho 390×844, com
     barra de status e barra de gestos, e reduz a escala se a
     janela for baixa.
   - Tela pequena (celular de verdade): ocupa a tela toda, sem
     moldura e sem barras falsas (o aparelho já tem as reais).
   ============================================================= */

import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { BatteryFull, Signal, Wifi } from 'lucide-react';
import type { ThemeMode } from '../types';
import { OverlayRootContext } from './OverlayRoot';
import './PhoneFrame.css';

const DEVICE_W = 390;
const DEVICE_H = 844;
const BEZEL = 10;

function useFrameLayout() {
  const read = () => {
    // Moldura só em telas grandes de computador: largas, altas o bastante
    // e com mouse. Celular (dedo) usa tela cheia em pé ou deitado.
    const coarse = window.matchMedia?.('(pointer: coarse)').matches ?? false;
    const framed = !coarse && window.innerWidth > 520 && window.innerHeight > 560;
    const scale = framed ? Math.min(1, (window.innerHeight - 72) / (DEVICE_H + BEZEL * 2)) : 1;
    return { framed, scale: Math.max(0.6, scale) };
  };
  const [layout, setLayout] = useState(read);
  useEffect(() => {
    const onResize = () => setLayout(read());
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);
  return layout;
}

function StatusBar() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const id = window.setInterval(() => setNow(new Date()), 20_000);
    return () => window.clearInterval(id);
  }, []);
  const time = now.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
  return (
    <div className="statusbar" aria-hidden="true">
      <span className="statusbar__time">{time}</span>
      <span className="statusbar__camera" />
      <span className="statusbar__icons">
        <Signal size={14} />
        <Wifi size={14} />
        <BatteryFull size={16} />
      </span>
    </div>
  );
}

interface Props {
  theme: ThemeMode;
  caption?: string;
  children: ReactNode;
}

export function PhoneFrame({ theme, caption, children }: Props) {
  const { framed, scale } = useFrameLayout();
  const [overlayRoot, setOverlayRoot] = useState<HTMLElement | null>(null);

  const screen = (
    <div className="app screen" data-theme={theme} data-framed={framed}>
      {framed && <StatusBar />}
      <div className="screen__content">
        <OverlayRootContext.Provider value={overlayRoot}>{children}</OverlayRootContext.Provider>
      </div>
      {framed && <div className="gesturebar" aria-hidden="true" />}
      <div className="overlay-root" ref={setOverlayRoot} />
    </div>
  );

  // 1.1 (I3): a estrutura é SEMPRE a mesma (palco > medida > aparelho > tela).
  // Só classes e estilos mudam entre "com moldura" e "tela cheia". Assim,
  // girar o celular ou redimensionar a janela não desmonta o app — a
  // navegação, o onboarding e os overlays continuam onde estavam.
  const outerW = (DEVICE_W + BEZEL * 2) * scale;
  const outerH = (DEVICE_H + BEZEL * 2) * scale;
  return (
    <div className={framed ? 'stage' : 'stage stage--full'}>
      <div className="stage__sizer" style={framed ? { width: outerW, height: outerH } : undefined}>
        <div className={framed ? 'device' : 'device device--none'} style={framed ? { transform: `scale(${scale})` } : undefined}>
          {screen}
        </div>
      </div>
      {framed && caption && <p className="stage__caption">{caption}</p>}
    </div>
  );
}
