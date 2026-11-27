package com.hubwise.books

import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.hubwise.books.data.ThemeMode
import com.hubwise.books.narration.PlaybackService
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.main.MainScaffold
import com.hubwise.books.ui.onboarding.OnboardingScreen
import com.hubwise.books.ui.splash.SplashScreen
import com.hubwise.books.ui.theme.DarkColors
import com.hubwise.books.ui.theme.HubWiseBooksTheme
import com.hubwise.books.ui.theme.HubWiseTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels { AppViewModel.Factory }

    /** A5: conectar à sessão de mídia mantém o serviço vivo enquanto o app está aberto */
    private var controller: ListenableFuture<MediaController>? = null

    override fun onStart() {
        super.onStart()
        if (com.hubwise.books.ui.expired.TestExpiryGate.isExpired(this)) return
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controller = MediaController.Builder(this, token).buildAsync()
    }

    override fun onStop() {
        // tocando, o serviço continua sozinho (primeiro plano); a conexão da tela é solta
        controller?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Abertura do sistema (Android 12+): fica na tela só até as preferências
        // carregarem (milissegundos); depois entra a nossa abertura animada.
        installSplashScreen().setKeepOnScreenCondition { vm.prefs.value == null }
        super.onCreate(savedInstanceState)
        val expired = com.hubwise.books.ui.expired.TestExpiryGate.isExpired(this)
        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val dark = (prefs?.theme ?: ThemeMode.DARK) == ThemeMode.DARK
            // ícones da barra de status claros no tema escuro e escuros no claro
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            // versão de teste vencida: só o aviso (nada de biblioteca nem leitura)
            if (expired) {
                HubWiseBooksTheme(dark = true) { com.hubwise.books.ui.expired.ExpiredScreen() }
            } else {
                HubWiseBooksApp(vm)
            }
        }
    }
}

/** O app inteiro: tema + o que aparece. Os testes de tela usam esta mesma função. */
@Composable
fun HubWiseBooksApp(vm: AppViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val p = prefs
    if (p == null) {
        // só por milissegundos, atrás da abertura do sistema
        Box(Modifier.fillMaxSize().background(DarkColors.bg))
        return
    }
    HubWiseBooksTheme(dark = p.theme == ThemeMode.DARK) {
        AppRoot(vm, onboardingDone = p.onboardingDone)
    }
}

/** Decide o que aparece: abertura → apresentação (só na 1ª vez) → abas. */
@Composable
fun AppRoot(vm: AppViewModel, onboardingDone: Boolean) {
    // sobrevive a girar a tela: a abertura não repete
    var splashDone by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(HubWiseTheme.colors.bg)) {
        when {
            !splashDone -> SplashScreen(onDone = { splashDone = true })
            !onboardingDone -> OnboardingScreen(onFinish = vm::completeOnboarding)
            else -> MainScaffold(vm)
        }
    }
}
