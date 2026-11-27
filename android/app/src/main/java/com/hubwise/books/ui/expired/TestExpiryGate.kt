package com.hubwise.books.ui.expired

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hubwise.books.BuildConfig
import com.hubwise.books.domain.TestExpiry
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.theme.HubWiseTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Guarda o maior horário já visto e diz se o teste acabou. */
object TestExpiryGate {
    private const val PREFS = "versao_teste"
    private const val KEY = "maior_horario"

    val expiresAt: Long get() = BuildConfig.TEST_EXPIRES_AT

    fun isTestBuild(): Boolean = expiresAt > 0

    fun isExpired(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        if (!isTestBuild()) return false
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = p.getLong(KEY, 0L)
        if (now > last) p.edit().putLong(KEY, now).apply()
        return TestExpiry.isExpired(expiresAt, now, last)
    }

    /** "03/12/2026" */
    fun expiresLabel(): String = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date(expiresAt))
}

@Composable
fun ExpiredScreen() {
    val c = HubWiseTheme.colors
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(AppIcons.Clock, contentDescription = null, tint = c.accent, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            "O período de teste terminou",
            style = MaterialTheme.typography.titleLarge,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Obrigado por testar o HubWise Books! Esta versão de teste valia até ${TestExpiryGate.expiresLabel()}. " +
                "Em breve o app estará disponível na loja.",
            style = MaterialTheme.typography.bodyLarge,
            color = c.text2,
            textAlign = TextAlign.Center,
        )
    }
}
