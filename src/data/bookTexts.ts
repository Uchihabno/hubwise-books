/* =============================================================
   Texto sincronizado de demonstração (Incremento 4).

   IMPORTANTE (honestidade): estes textos NÃO são os originais.
   São resumos curtos escritos para o protótipo, frase a frase, só
   para demonstrar o destaque da frase atual e o "tocar para ir até
   a frase". No app real, o texto vem do próprio arquivo importado
   e o tempo de cada frase vem do motor de voz.
   Capítulos sem texto aqui mostram um aviso na tela.
   ============================================================= */

type Texts = Record<string, Record<number, string[]>>;

const TEXTS: Texts = {
  'dom-casmurro': {
    0: [
      'Voltando de trem para o Engenho Novo, o narrador encontra um jovem poeta do bairro, que conhece só de vista.',
      'O rapaz puxa conversa e começa a recitar os próprios versos.',
      'Cansado, o narrador fecha os olhos algumas vezes, e o poeta percebe.',
      'Ofendido, o rapaz passa a chamá-lo de Dom Casmurro, e o apelido se espalha pela vizinhança.',
      'O narrador explica que casmurro, ali, não é teimoso: é homem calado e metido consigo.',
      'Sem um título melhor, decide dar esse nome ao livro que vai escrever.',
    ],
    1: [
      'Bento Santiago conta que vive sozinho numa casa construída igual à da sua infância.',
      'Quis reproduzir a casa antiga para unir as duas pontas da vida: a velhice e a adolescência.',
      'Não conseguiu: a casa é a mesma, mas ele já não é.',
      'Pensou em escrever sobre direito, filosofia ou política, e desistiu de cada ideia.',
      'Decidiu então contar a própria história, para reviver as lembranças.',
    ],
    2: [
      'Ainda menino, Bentinho ouve sem querer uma conversa na sala de casa.',
      'José Dias, o agregado, alerta Dona Glória sobre a amizade do filho com Capitu, a vizinha.',
      'Ele lembra a promessa da mãe de fazer de Bentinho um padre.',
      'Escondido atrás da porta, o menino descobre o que sente pela amiga.',
    ],
    3: [
      'José Dias encerra a denúncia com uma de suas expressões preferidas.',
      'Ele adora superlativos e diz que cumpriu um dever amaríssimo.',
      'Os superlativos davam peso às suas ideias e solenidade ao seu jeito de falar.',
      'Bentinho, ainda escondido, guarda a palavra e tudo o que ouviu.',
    ],
  },
  'o-alienista': {
    0: [
      'O médico Simão Bacamarte volta da Europa e se instala em Itaguaí.',
      'Dedica-se inteiramente à ciência e casa com Dona Evarista, escolhida por razões práticas.',
      'Fascinado pelo estudo da loucura, propõe construir um hospício na vila.',
      'A Câmara aprova o projeto, e nasce a Casa Verde.',
    ],
    1: [
      'A Casa Verde abre as portas e logo recebe os primeiros internos.',
      'Bacamarte observa cada caso com rigor e classifica os tipos de loucura.',
      'A vila se espanta com a quantidade de pessoas recolhidas.',
      'Ainda assim, o médico segue convicto de que serve à ciência.',
    ],
  },
  'a-metamorfose': {
    0: [
      'Certa manhã, Gregor Samsa acorda transformado num inseto monstruoso.',
      'Sua primeira preocupação é ter perdido o trem para o trabalho.',
      'A família bate à porta, cada vez mais aflita, sem entender o atraso.',
      'O gerente da firma aparece em casa para cobrar explicações.',
      'Com muito esforço, Gregor abre a porta, e todos recuam assustados.',
      'O pai o empurra de volta para o quarto, e a porta se fecha.',
    ],
  },
};

export const textFor = (bookId: string, chapterIndex: number): string[] | null => TEXTS[bookId]?.[chapterIndex] ?? null;

/**
 * Divide a duração do capítulo entre as frases, proporcional ao tamanho de cada uma.
 * Devolve o segundo em que cada frase começa.
 */
export function sentenceStarts(sentences: string[], durationSec: number): number[] {
  const total = sentences.reduce((n, s) => n + s.length, 0) || 1;
  let acc = 0;
  return sentences.map((s) => {
    const start = (acc / total) * durationSec;
    acc += s.length;
    return start;
  });
}

/** Índice da frase que está sendo lida no segundo `sec`. */
export function sentenceAt(starts: number[], sec: number): number {
  let i = 0;
  while (i + 1 < starts.length && starts[i + 1] <= sec) i++;
  return i;
}
