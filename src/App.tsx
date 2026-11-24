/* =============================================================
   Raiz do app: monta os "provedores" e decide o que mostrar.

   Ordem de abertura:  Splash → (Onboarding, só no 1º uso) → App
   Dentro do app:      aba atual + telas empilhadas + barra inferior
   ============================================================= */

import { useCallback, useState } from 'react';
import { Headphones } from 'lucide-react';
import { StoreProvider, useStore } from './state/store';
import { ErrorBoundary } from './components/ErrorBoundary';
import { NavProvider, ROUTES_WITH_NAV, useNav } from './navigation/NavProvider';
import type { Route, TabId } from './navigation/NavProvider';
import { PhoneFrame } from './components/PhoneFrame';
import { ToastProvider } from './components/overlays';
import { BottomNav } from './components/BottomNav';
import { MiniPlayer } from './components/MiniPlayer';
import { Splash } from './screens/Splash';
import { Onboarding } from './screens/Onboarding';
import { TabPlaceholder } from './screens/TabPlaceholder';
import { ProfileFoundation } from './screens/ProfileFoundation';
import { ComponentsGuide } from './screens/ComponentsGuide';
import { Home } from './screens/Home';
import { Library } from './screens/Library';
import { BookDetails } from './screens/BookDetails';
import { ImportBook } from './screens/ImportBook';
import { Processing } from './screens/Processing';
import { NarrationSetup } from './screens/NarrationSetup';
import { chapterProgress } from './state/selectors';

function TabScreen({ tab }: { tab: TabId }) {
  switch (tab) {
    case 'home':
      return <Home />;
    case 'library':
      return <Library />;
    case 'player':
      return (
        <TabPlaceholder
          title="Player"
          icon={Headphones}
          increment={4}
          upcoming={[
            'Capa em destaque, play/pause, voltar 15s e avançar 30s',
            'Barra de progresso interativa, capítulos e velocidade',
            'Timer de desligamento, favoritos e texto sincronizado',
          ]}
        >
          <LoadedBookNote />
        </TabPlaceholder>
      );
    case 'profile':
      return <ProfileFoundation />;
  }
}

function RouteScreen({ route }: { route: Route }) {
  switch (route.name) {
    case 'components':
      return <ComponentsGuide />;
    case 'details':
      return <BookDetails bookId={route.bookId} />;
    case 'import':
      return <ImportBook />;
    case 'processing':
      return <Processing fileId={route.fileId} />;
    case 'narration':
      return <NarrationSetup bookId={route.bookId} />;
  }
}

const routeKey = (r: Route): string => ('bookId' in r ? `${r.name}:${r.bookId}` : r.name);

/** Na aba Player (Incremento 4), mostra qual livro já está carregado. */
function LoadedBookNote() {
  const { state } = useStore();
  const book = state.books.find((b) => b.id === state.player.bookId);
  if (!book) return null;
  return (
    <p className="t-body loaded-note">
      Livro carregado: <strong>{book.title}</strong>, {book.chapters[book.position.chapterIndex]?.title}. Os controles de
      reprodução chegam no Incremento 4.
    </p>
  );
}

function MainApp() {
  const { tab, stack, current, setTab } = useNav();
  const { state } = useStore();
  const showNav = !current || ROUTES_WITH_NAV.includes(current.name);

  // Mini-player: só com livro carregado, fora da aba Player e onde há barra inferior
  const loaded = state.books.find((b) => b.id === state.player.bookId);
  const showMini = Boolean(loaded) && showNav && tab !== 'player';

  return (
    <>
      {/* key muda a cada tela empilhada (M8): Detalhes de A → Detalhes de B não reaproveita estado */}
      <main className="app-main" key={current ? `${tab}-${stack.length}-${routeKey(current)}` : tab}>
        {current ? <RouteScreen route={current} /> : <TabScreen tab={tab} />}
      </main>
      {showMini && loaded && (
        <MiniPlayer
          title={loaded.title}
          author={loaded.author}
          chapter={loaded.chapters[loaded.position.chapterIndex]?.title ?? ''}
          art={loaded.cover}
          progress={chapterProgress(loaded)}
          playing={state.player.isPlaying}
          onTogglePlay={() => setTab('player')}
          onOpen={() => setTab('player')}
        />
      )}
      {showNav && <BottomNav active={tab} onChange={setTab} />}
    </>
  );
}

function Root() {
  const { state, dispatch } = useStore();
  const [splashDone, setSplashDone] = useState(false);
  const finishSplash = useCallback(() => setSplashDone(true), []);
  const finishOnboarding = useCallback(() => dispatch({ type: 'onboarding/complete' }), [dispatch]);

  let content;
  if (!splashDone) content = <Splash onDone={finishSplash} />;
  else if (!state.onboardingDone) content = <Onboarding onFinish={finishOnboarding} />;
  else content = <MainApp />;

  return (
    <PhoneFrame theme={state.prefs.theme} caption="Protótipo interativo · Incremento 3 — Criar · conversão e áudio do livro simulados">
      {/* key: ao reiniciar a demo, a navegação volta do zero (aba Início) */}
      <NavProvider key={String(state.onboardingDone)}>
        <ToastProvider>{content}</ToastProvider>
      </NavProvider>
    </PhoneFrame>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <StoreProvider>
        <Root />
      </StoreProvider>
    </ErrorBoundary>
  );
}
