/* Perfil provisório do Incremento 1.
   Além do aviso do que vem no Incremento 4, traz as ferramentas
   que permitem VALIDAR a fundação: tema, estado do armazenamento,
   suporte de voz e reinício da demonstração (refazer o onboarding). */

import { useState } from 'react';
import { Moon, RotateCcw, UserRound } from 'lucide-react';
import { Button, Toggle } from '../components/controls';
import { ConfirmDialog, useToast } from '../components/overlays';
import { useStore } from '../state/store';
import { isSpeechSupported } from '../services/speech';
import { useDeviceVoices } from '../hooks/useDeviceVoices';
import { TabPlaceholder } from './TabPlaceholder';

export function ProfileFoundation() {
  const { state, dispatch, storageAvailable } = useStore();
  const toast = useToast();
  const [confirmReset, setConfirmReset] = useState(false);
  const speech = isSpeechSupported();
  const voices = useDeviceVoices(); // 1.1 (M3): atualiza quando as vozes chegam
  const ptVoice = speech && voices.count > 0;

  return (
    <TabPlaceholder
      title="Perfil"
      icon={UserRound}
      increment={4}
      upcoming={[
        'Avatar, nome e estatísticas de escuta',
        'Voz, velocidade e idioma padrão',
        'Armazenamento, privacidade e Sobre (v0.1.0)',
      ]}
    >
      <section className="tools" aria-labelledby="tools-title">
        <h2 id="tools-title" className="t-headline">
          Ferramentas da demonstração
        </h2>
        <Toggle
          icon={Moon}
          label="Tema escuro"
          description="Muda o tema na hora e fica salvo."
          checked={state.prefs.theme === 'dark'}
          onChange={(dark) => {
            dispatch({ type: 'prefs/update', patch: { theme: dark ? 'dark' : 'light' } });
            toast(dark ? 'Tema escuro ativado' : 'Tema claro ativado', 'success');
          }}
        />
        <div className="tools__status">
          <span className={`tools__dot ${storageAvailable ? '' : 'is-off'}`} />
          <div>
            <p className="t-label">Armazenamento local {storageAvailable ? 'ativo' : 'indisponível'}</p>
            <p className="t-caption c-2">
              {storageAvailable
                ? 'Preferências e progresso são salvos neste navegador.'
                : 'O app funciona normalmente, mas nada será guardado ao fechar.'}
            </p>
          </div>
        </div>
        <div className="tools__status">
          <span className={`tools__dot ${ptVoice ? '' : 'is-off'}`} />
          <div>
            <p className="t-label">
              Voz do navegador (apoio) {ptVoice ? (voices.natural ? '· qualidade natural' : '· qualidade básica') : speech ? 'sem voz em português' : 'indisponível'}
            </p>
            <p className="t-caption c-2">
              {ptVoice
                ? `Melhor voz encontrada: ${voices.bestName} (${voices.count} em português).`
                : 'As prévias serão visuais, sem som. Nada quebra.'}
            </p>
            {ptVoice && !voices.natural && (
              <p className="t-caption c-2">
                Para vozes mais humanas: no computador, abra no Microsoft Edge; no Android, em Configurações › Texto
                para fala, use os Serviços de fala do Google e baixe a voz em português.
              </p>
            )}
          </div>
        </div>
        <div className="tools__buttons">
          <Button variant="secondary" icon={RotateCcw} block onClick={() => setConfirmReset(true)}>
            Reiniciar demonstração
          </Button>
        </div>
      </section>

      <ConfirmDialog
        open={confirmReset}
        title="Reiniciar demonstração?"
        message="A biblioteca de exemplo, as preferências e o progresso voltam ao início, e o onboarding aparece de novo."
        confirmLabel="Reiniciar"
        tone="danger"
        onCancel={() => setConfirmReset(false)}
        onConfirm={() => {
          setConfirmReset(false);
          dispatch({ type: 'demo/reset' });
        }}
      />
    </TabPlaceholder>
  );
}
