package com.hubwise.books.domain

/*
 * Versão de teste com validade (antes do lançamento): depois da data, o app
 * só mostra o aviso de que o teste acabou. Para não "renovar" atrasando o
 * relógio do celular, vale o maior horário já visto pelo app.
 */
object TestExpiry {
    /** horário a considerar: o relógio atual ou o maior já visto, o que for maior */
    fun effectiveNow(now: Long, lastSeen: Long): Long = maxOf(now, lastSeen)

    /** expiresAt = 0: versão sem validade */
    fun isExpired(expiresAt: Long, now: Long, lastSeen: Long): Boolean =
        expiresAt > 0 && effectiveNow(now, lastSeen) >= expiresAt
}
