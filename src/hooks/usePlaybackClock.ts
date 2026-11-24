/* =============================================================
   Relógio do player (Incremento 4).
   Enquanto estiver tocando, a cada segundo despacha "player/tick"
   com o tempo de relógio que passou de verdade (o navegador pode
   atrasar timers em segundo plano; limitamos a 5 s por batida).
   - A cada 15 s pede para gravar a posição (player/checkpoint),
     sem gravar a cada segundo (decisão T4).
   - Lembrete de pausa: depois de 30 ou 60 min seguidos, avisa.
   - Avisa quando o timer de desligamento ou o fim do livro pausam.
   O áudio do livro é SIMULADO no protótipo: só o tempo anda.
   No Android: MediaSessionService + ExoPlayer, com o progresso
   salvo no Room a cada poucos segundos e ao pausar.
   ============================================================= */

import { useEffect, useRef } from 'react';
import { useStore } from '../state/store';
import { useToast } from '../components/overlays';

export function usePlaybackClock() {
  const { state, dispatch } = useStore();
  const toast = useToast();
  const { isPlaying, sleepTimer } = state.player;
  const book = state.books.find((b) => b.id === state.player.bookId);
  const breakMin = state.prefs.readingBreak === 'off' ? 0 : Number(state.prefs.readingBreak);

  const sinceCheckpoint = useRef(0);
  const continuous = useRef(0); // segundos seguidos tocando (lembrete de pausa)

  useEffect(() => {
    if (!isPlaying) return;
    let last = performance.now();
    const id = window.setInterval(() => {
      const now = performance.now();
      // Em segundo plano o navegador atrasa os timers (às vezes 1 batida por minuto);
      // aceitamos saltos maiores nesse caso para o tempo não "atrasar" (revisão do Inc. 4, M1).
      const realSec = Math.min(document.hidden ? 120 : 5, (now - last) / 1000);
      last = now;
      dispatch({ type: 'player/tick', realSec });
      sinceCheckpoint.current += realSec;
      if (sinceCheckpoint.current >= 15) {
        sinceCheckpoint.current = 0;
        dispatch({ type: 'player/checkpoint' });
      }
      continuous.current += realSec;
      if (breakMin > 0 && continuous.current >= breakMin * 60) {
        continuous.current = 0;
        toast(`Você está ouvindo há ${breakMin} minutos. Que tal uma pausa?`);
      }
    }, 1000);
    return () => window.clearInterval(id);
  }, [isPlaying, breakMin, dispatch, toast]);

  // Avisos quando a reprodução para sozinha
  const prev = useRef({ isPlaying, sleepMode: sleepTimer.mode, completed: book?.completed ?? false });
  useEffect(() => {
    const p = prev.current;
    if (p.isPlaying && !isPlaying) {
      continuous.current = 0;
      // Pausa automática (timer, fim do capítulo ou do livro) acontece num "tick",
      // que não grava; então pedimos a gravação aqui para não perder a posição.
      dispatch({ type: 'player/checkpoint' });
      if (book?.completed && !p.completed) toast(`Fim de “${book.title}”. Livro concluído!`, 'success');
      else if (p.sleepMode !== 'off' && sleepTimer.mode === 'off') toast('Timer de desligamento: reprodução pausada');
    }
    prev.current = { isPlaying, sleepMode: sleepTimer.mode, completed: book?.completed ?? false };
  }, [isPlaying, sleepTimer.mode, book?.completed, book?.title, toast, dispatch]);
}
