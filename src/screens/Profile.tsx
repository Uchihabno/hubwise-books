/* =============================================================
   Perfil (Incremento 4).
   Estatísticas reais da sessão, configurações em sheets, dados e
   privacidade, e Sobre (versão 0.1.0, créditos das vozes).
   Toda configuração aqui muda o estado de verdade e fica salva.
   ============================================================= */

import { useState } from 'react';
import type { ReactNode } from 'react';
import {
  BookCheck,
  Check,
  ChevronRight,
  Clock,
  Coffee,
  Database,
  Gauge,
  Info,
  LayoutGrid,
  LibraryBig,
  Mic,
  Moon,
  PauseCircle,
  RotateCcw,
  ShieldCheck,
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { Toggle } from '../components/controls';
import { TopBar } from '../components/layout';
import { SpeedStepper } from '../components/progress';
import { BottomSheet, ConfirmDialog, useToast } from '../components/overlays';
import { VoiceCard } from '../components/VoiceCard';
import { useStore } from '../state/store';
import { useNav } from '../navigation/NavProvider';
import { useVoicePreview } from '../hooks/useVoicePreview';
import { VOICES, voiceById } from '../data/voices';
import { STORAGE_KEY } from '../state/persistence';
import { formatSpeed } from '../services/format';
import { isStarted } from '../state/selectors';
import type { ReadingBreak } from '../types';
import './Profile.css';

type Sheet = 'voice' | 'speed' | 'break' | 'privacy' | 'about' | null;

const BREAKS: Array<{ value: ReadingBreak; label: string }> = [
  { value: 'off', label: 'Desligado' },
  { value: '30', label: 'A cada 30 minutos' },
  { value: '60', label: 'A cada 60 minutos' },
];

export function Profile() {
  const { state, dispatch, storageAvailable } = useStore();
  const { push } = useNav();
  const toast = useToast();
  const preview = useVoicePreview();
  const [sheet, setSheet] = useState<Sheet>(null);
  const [confirmReset, setConfirmReset] = useState(false);
  const { prefs, books, stats } = state;

  const finished = books.filter((b) => b.completed).length;
  const inProgress = books.filter((b) => !b.completed && isStarted(b)).length;
  const hours = stats.listenedSec / 3600;
  const listened = hours >= 1 ? `${hours.toFixed(1).replace('.', ',')} h` : `${Math.floor(stats.listenedSec / 60)} min`;
  const setPref = (patch: Partial<typeof prefs>) => dispatch({ type: 'prefs/update', patch });
  const close = () => {
    preview.stop();
    setSheet(null);
  };

  let storedKb = 0;
  try {
    storedKb = Math.max(0, Math.round(((window.localStorage.getItem(STORAGE_KEY)?.length ?? 0) * 2) / 1024));
  } catch {
    storedKb = 0;
  }

  return (
    <div className="screen-scroll enter-fade">
      <TopBar large title="Perfil" />
      <div className="screen-pad profile">
        <header className="profile__me">
          <span className="profile__avatar" aria-hidden="true">
            B
          </span>
          <div>
            <p className="t-headline">Bruno</p>
            <p className="t-caption c-2">Conta de demonstração · dados só neste aparelho</p>
          </div>
        </header>

        <ul className="stats" aria-label="Suas estatísticas">
          <Stat icon={Clock} value={listened} label="Tempo ouvido" />
          <Stat icon={LibraryBig} value={String(books.length)} label="Na biblioteca" />
          <Stat icon={BookCheck} value={String(finished)} label="Concluídos" />
          <Stat icon={PauseCircle} value={String(inProgress)} label="Em andamento" />
        </ul>

        <Section title="Narração">
          <Row icon={Mic} label="Voz padrão" value={voiceById(prefs.defaultVoice).name} onClick={() => setSheet('voice')} />
          <Row icon={Gauge} label="Velocidade padrão" value={formatSpeed(prefs.defaultSpeed)} onClick={() => setSheet('speed')} />
          <Row
            icon={Coffee}
            label="Lembrete de pausa"
            value={BREAKS.find((b) => b.value === prefs.readingBreak)?.label ?? ''}
            onClick={() => setSheet('break')}
          />
          <Toggle
            icon={PauseCircle}
            label="Pausar entre capítulos"
            description="Ao terminar um capítulo, a reprodução para."
            checked={prefs.pauseBetweenChapters}
            onChange={(v) => setPref({ pauseBetweenChapters: v })}
          />
        </Section>

        <Section title="Aparência">
          <Toggle
            icon={Moon}
            label="Tema escuro"
            description="Muda o tema na hora e fica salvo."
            checked={prefs.theme === 'dark'}
            onChange={(dark) => {
              setPref({ theme: dark ? 'dark' : 'light' });
              toast(dark ? 'Tema escuro ativado' : 'Tema claro ativado', 'success');
            }}
          />
        </Section>

        <Section title="Dados e privacidade">
          <Row
            icon={ShieldCheck}
            label="Privacidade"
            value="Tudo fica no aparelho"
            onClick={() => setSheet('privacy')}
          />
          <div className="prow prow--static">
            <Database size={20} aria-hidden="true" />
            <span className="prow__text">
              <span className="t-body">Armazenamento</span>
              <span className="t-caption c-2">
                {storageAvailable
                  ? `Ativo · ${storedKb} KB de preferências e progresso`
                  : 'Indisponível neste navegador: nada é guardado ao fechar'}
              </span>
            </span>
          </div>
          <button type="button" className="prow prow--danger" onClick={() => setConfirmReset(true)}>
            <RotateCcw size={20} aria-hidden="true" />
            <span className="prow__text">
              <span className="t-body">Apagar dados e recomeçar</span>
              <span className="t-caption">Volta a biblioteca de exemplo e o onboarding</span>
            </span>
          </button>
        </Section>

        <Section title="Sobre">
          <Row icon={Info} label="Sobre o HubWise Books" value="Versão 0.1.0" onClick={() => setSheet('about')} />
          <Row icon={LayoutGrid} label="Guia de componentes" value="Para validar o design" onClick={() => push({ name: 'components' })} />
        </Section>
      </div>

      <BottomSheet open={sheet === 'voice'} onClose={close} title="Voz padrão" description="Usada ao narrar novos livros.">
        <div className="profile__voices" role="radiogroup" aria-label="Voz padrão">
          {VOICES.map((v) => (
            <VoiceCard
              key={v.id}
              voice={v}
              selected={prefs.defaultVoice === v.id}
              previewing={preview.playingId === v.id}
              onSelect={() => setPref({ defaultVoice: v.id })}
              onPreview={() => {
                dispatch({ type: 'player/pause' }); // a prévia não toca por cima do livro
                preview.toggle(v.id, prefs.defaultSpeed);
              }}
            />
          ))}
        </div>
      </BottomSheet>

      <BottomSheet open={sheet === 'speed'} onClose={close} title="Velocidade padrão" description="Usada ao narrar novos livros.">
        <SpeedStepper value={prefs.defaultSpeed} onChange={(s) => setPref({ defaultSpeed: s })} />
      </BottomSheet>

      <BottomSheet open={sheet === 'break'} onClose={close} title="Lembrete de pausa" description="Um aviso depois de um tempo ouvindo sem parar.">
        <div className="action-list" role="radiogroup" aria-label="Lembrete de pausa">
          {BREAKS.map((b) => (
            <button
              key={b.value}
              type="button"
              role="radio"
              aria-checked={prefs.readingBreak === b.value}
              className="action-row"
              onClick={() => {
                setPref({ readingBreak: b.value });
                setSheet(null);
              }}
            >
              <span className="t-body sort-label">{b.label}</span>
              {prefs.readingBreak === b.value && <Check size={20} className="sort-check" aria-hidden="true" />}
            </button>
          ))}
        </div>
      </BottomSheet>

      <BottomSheet open={sheet === 'privacy'} onClose={close} title="Privacidade">
        <div className="profile__text">
          <p className="t-body">Seus livros, o progresso e as preferências ficam só neste aparelho. Nada é enviado para a internet.</p>
          <p className="t-body">No app Android, as vozes também rodam no próprio celular: o texto dos livros não sai do aparelho.</p>
          <p className="t-caption c-2">Para apagar tudo, use “Apagar dados e recomeçar”.</p>
        </div>
      </BottomSheet>

      <BottomSheet open={sheet === 'about'} onClose={close} title="HubWise Books" description="Versão 0.1.0 · protótipo">
        <div className="profile__text">
          <p className="t-body">Conhecimento que acompanha você. Uma extensão do ecossistema HubWise.</p>
          <p className="t-label">Vozes</p>
          <ul className="credits">
            <li className="t-caption">Santa · modelo Kokoro (licença Apache 2.0)</li>
            <li className="t-caption">Faber e Cadu · modelos Piper (dados de treino CC0; licença do modelo-base do Faber em verificação)</li>
            <li className="t-caption">Fonemização em português: eSpeak NG (GPL-3.0), em avaliação para a versão final</li>
          </ul>
          <p className="t-label">Neste protótipo</p>
          <ul className="credits">
            <li className="t-caption">A importação, a conversão e o áudio dos livros são simulados.</li>
            <li className="t-caption">As prévias das vozes são amostras gravadas com os próprios modelos.</li>
            <li className="t-caption">Os livros de exemplo são obras em domínio público.</li>
          </ul>
        </div>
      </BottomSheet>

      <ConfirmDialog
        open={confirmReset}
        title="Apagar dados e recomeçar?"
        message="Livros importados, progresso, estatísticas e preferências serão apagados deste aparelho. A biblioteca de exemplo e o onboarding voltam."
        confirmLabel="Apagar e recomeçar"
        tone="danger"
        onCancel={() => setConfirmReset(false)}
        onConfirm={() => {
          setConfirmReset(false);
          dispatch({ type: 'demo/reset' });
        }}
      />
    </div>
  );
}

function Stat({ icon: Icon, value, label }: { icon: LucideIcon; value: string; label: string }) {
  return (
    <li className="stat">
      <Icon size={18} aria-hidden="true" />
      <span className="t-headline">{value}</span>
      <span className="t-caption c-2">{label}</span>
    </li>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="psection" aria-label={title}>
      <h2 className="t-label c-2 psection__title">{title}</h2>
      <div className="psection__body">{children}</div>
    </section>
  );
}

function Row({ icon: Icon, label, value, onClick }: { icon: LucideIcon; label: string; value: string; onClick: () => void }) {
  return (
    <button type="button" className="prow" onClick={onClick}>
      <Icon size={20} aria-hidden="true" />
      <span className="prow__text">
        <span className="t-body">{label}</span>
        <span className="t-caption c-2">{value}</span>
      </span>
      <ChevronRight size={18} className="prow__chev" aria-hidden="true" />
    </button>
  );
}
