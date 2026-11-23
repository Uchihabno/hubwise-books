/* Ponto de entrada: carrega fontes e estilos globais e monta o app. */
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
// Montserrat embutida no arquivo final (funciona offline e na página publicada)
import '@fontsource/montserrat/latin-400.css';
import '@fontsource/montserrat/latin-500.css';
import '@fontsource/montserrat/latin-600.css';
import '@fontsource/montserrat/latin-700.css';
import './styles/tokens.css';
import './styles/global.css';
import App from './App';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
