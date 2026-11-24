# HubWise Books — Protótipo interativo

> "Conhecimento que acompanha você."

Protótipo navegável do app Android **HubWise Books**, feito em React + TypeScript para validar a experiência antes da versão nativa em Kotlin + Jetpack Compose.

**Status:** Etapa 1 (protótipo) concluída — Incrementos 1 a 4 aprovados pelo PO em 23/11/2026. Próximo: Etapa 2 (app Android), ver docs/PLANO-ETAPA-2.md

## Como rodar no seu computador

Pré-requisito: [Node.js](https://nodejs.org) 20 ou superior.

```bash
npm install      # baixa as dependências (só na primeira vez)
npm run dev      # abre em http://localhost:5173 e recarrega sozinho ao salvar
npm run build    # gera dist/index.html — um arquivo único, abre direto no navegador
```

## Estrutura de pastas

```
src/
  types/          Modelo de dados (Book, Chapter, Prefs…) — vira data classes Kotlin
  data/           Dados de demonstração (livros em domínio público, vozes)
  state/          Estado global: ações, reducer, persistência local
  navigation/     Abas + pilha de telas + "voltar"
  services/       Funções sem tela: formatação, voz do navegador
  hooks/          Lógica reutilizável com React (ex.: prévia de voz)
  components/     Peças de interface reutilizáveis
  screens/        Telas (Splash, Onboarding, provisórias e guia de componentes)
  styles/         Design tokens e estilos globais
docs/DECISOES.md  Registro das decisões técnicas e de produto
```

## O que existe no Incremento 1

- Design tokens (tema escuro e claro), tipografia Montserrat embutida
- Moldura Android (barra de status, barra de gestos) e modo tela cheia no celular
- Navegação: 4 abas, pilha de telas e "voltar" (botão ou tecla Esc)
- Estado global com persistência local resiliente
- Componentes: Button, IconButton, Chip, Toggle, SegmentedControl, ProgressBar,
  ProgressSlider, SpeedStepper, Cover, VoiceCard, MiniPlayer, BottomSheet,
  ConfirmDialog, Toast, TopBar, SectionHeader, EmptyState, BottomNav, Logo
- Splash e Onboarding completos
- Guia de componentes (Perfil ou Início › "Ver guia de componentes")

## Simulações (transparência)

Nada é convertido, gerado ou enviado. As prévias de voz usam a voz do próprio
navegador (Web Speech API) apenas como demonstração; sem suporte, viram animação.
