package com.hubwise.books.spiketts

/**
 * Parágrafo de exemplo (586 caracteres, Requisito 2.3). Contém "HubWise Books" e
 * "HubWise" para exercitar o dicionário de pronúncia (Requisito 2.4).
 *
 * Fica numa constante Kotlin, e não em strings.xml, para poder ser testado num
 * teste unitário comum (JVM), sem Robolectric.
 */
object TextoExemplo {
    const val PARAGRAFO: String =
        "O HubWise Books transforma os seus livros em audiobooks, direto no celular e sem " +
            "precisar de internet. Basta abrir o HubWise, escolher uma voz e apertar o botão " +
            "para ouvir a leitura. Neste teste, queremos saber se cada voz consegue falar mais " +
            "rápido do que o tempo real, sem esquentar o aparelho nem gastar memória demais. " +
            "Vamos medir quanto tempo o modelo leva para carregar, quanto tempo leva para gerar " +
            "o áudio e quantos segundos de fala saem a cada segundo de processamento. Se tudo " +
            "correr bem, o HubWise Books poderá ler capítulos inteiros enquanto você caminha, " +
            "viaja ou descansa."
}
