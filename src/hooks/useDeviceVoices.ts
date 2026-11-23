/* Informações das vozes do aparelho, sempre atualizadas.
   1.1 (M3): a lista de vozes chega atrasada em alguns navegadores;
   este hook redesenha a tela quando ela muda. */

import { useEffect, useState } from 'react';
import { getDeviceVoiceInfo, onVoicesChanged } from '../services/speech';

export function useDeviceVoices() {
  const [info, setInfo] = useState(getDeviceVoiceInfo);
  useEffect(() => onVoicesChanged(() => setInfo(getDeviceVoiceInfo())), []);
  return info;
}
