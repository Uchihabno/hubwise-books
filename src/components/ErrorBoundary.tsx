/* =============================================================
   Rede de segurança (Incremento 1.1 — B1).

   Se qualquer tela der erro durante o desenho, em vez de uma
   página em branco o usuário vê esta tela, com duas saídas:
   tentar de novo ou restaurar os dados (apaga o que está salvo
   neste navegador e recomeça a demonstração).

   No React isso só existe como "class component" — é o único
   lugar do projeto que usa esse formato.
   No Android, o papel equivalente é um tratamento de erro no
   ViewModel que leva a um estado "Erro" com ação de recuperar.
   ============================================================= */

import { Component } from 'react';
import type { ErrorInfo, ReactNode } from 'react';
import { STORAGE_KEY } from '../state/persistence';
import './ErrorBoundary.css';

interface State {
  failed: boolean;
}

export class ErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { failed: false };

  static getDerivedStateFromError(): State {
    return { failed: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    // Fica no console para quem estiver depurando; o usuário não vê detalhes técnicos.
    console.error('[HubWise Books] erro ao desenhar a tela', error, info.componentStack);
  }

  private restore = () => {
    try {
      window.localStorage.removeItem(STORAGE_KEY);
    } catch {
      // armazenamento indisponível: não há o que apagar
    }
    window.location.reload();
  };

  render() {
    if (!this.state.failed) return this.props.children;
    return (
      <main className="crash" role="alert">
        <div className="crash__card">
          <h1 className="crash__title">Algo deu errado</h1>
          <p className="crash__text">
            Uma tela não conseguiu abrir. Você pode tentar de novo. Se o problema continuar, restaure os dados: a
            demonstração recomeça do início.
          </p>
          <button type="button" className="crash__btn crash__btn--primary" onClick={() => this.setState({ failed: false })}>
            Tentar de novo
          </button>
          <button type="button" className="crash__btn" onClick={this.restore}>
            Restaurar dados
          </button>
        </div>
      </main>
    );
  }
}
