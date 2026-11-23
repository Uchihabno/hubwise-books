/* Hook que controla UMA prévia de voz por vez e informa à tela
   qual voz está tocando e se foi com voz real ou simulada. */

import { useCallback, useEffect, useRef, useState } from 'react';
import type { VoiceId } from '../types';
import { voiceById } from '../data/voices';
import { isSpeechSupported, previewVoice } from '../services/speech';
import type { PreviewHandle, PreviewMode } from '../services/speech';

export function useVoicePreview() {
  const [playingId, setPlayingId] = useState<VoiceId | null>(null);
  const [lastMode, setLastMode] = useState<PreviewMode | null>(null);
  const [lastVoiceName, setLastVoiceName] = useState<string | null>(null);
  const [lastVoiceId, setLastVoiceId] = useState<VoiceId | null>(null);
  const handle = useRef<PreviewHandle | null>(null);

  const stop = useCallback(() => {
    handle.current?.cancel();
    handle.current = null;
    setPlayingId(null);
  }, []);

  const toggle = useCallback(
    (voiceId: VoiceId, speed = 1) => {
      if (playingId === voiceId) return stop();
      handle.current?.cancel();
      const h = previewVoice(voiceById(voiceId).sample, voiceId, speed);
      handle.current = h;
      setPlayingId(voiceId);
      setLastVoiceName(h.voiceName);
      setLastVoiceId(voiceId);
      h.done.then((mode) => {
        if (handle.current !== h) return; // outra prévia já começou
        handle.current = null;
        setLastMode(mode);
        setPlayingId(null);
      });
    },
    [playingId, stop],
  );

  // Sai da tela → para o som
  useEffect(() => () => handle.current?.cancel(), []);

  return { playingId, toggle, stop, lastMode, lastVoiceName, lastVoiceId, supported: isSpeechSupported() };
}
