package com.hubwise.books.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestExpiryTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test fun sem_validade_nunca_expira() {
        assertFalse(TestExpiry.isExpired(expiresAt = 0, now = Long.MAX_VALUE / 2, lastSeen = 0))
    }

    @Test fun expira_na_data() {
        val exp = 10 * day
        assertFalse(TestExpiry.isExpired(exp, now = 9 * day, lastSeen = 0))
        assertTrue(TestExpiry.isExpired(exp, now = 10 * day, lastSeen = 0))
    }

    @Test fun atrasar_o_relogio_nao_renova() {
        val exp = 10 * day
        // o app já viu o dia 11; o relógio voltou para o dia 5
        assertTrue(TestExpiry.isExpired(exp, now = 5 * day, lastSeen = 11 * day))
    }
}
