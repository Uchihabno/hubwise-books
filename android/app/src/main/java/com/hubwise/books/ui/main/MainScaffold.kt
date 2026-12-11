package com.hubwise.books.ui.main

import androidx.compose.runtime.getValue

import android.net.Uri
import com.hubwise.books.ui.importer.ImportScreen
import com.hubwise.books.ui.importer.ProcessingScreen
import java.util.UUID
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.hubwise.books.ui.player.MiniPlayer
import com.hubwise.books.ui.player.PlayerScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.hubwise.books.ui.details.DetailsScreen
import com.hubwise.books.ui.home.HomeScreen
import com.hubwise.books.ui.library.LibraryScreen
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.theme.HubWiseTheme

/**
 * As 3 abas da barra inferior (UX 2.0 · D1: o Player saiu da barra e virou
 * tela cheia, aberta pelo mini player). `route` é o grupo da aba; `start`, a tela inicial dela.
 */
enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Início", AppIcons.House),
    LIBRARY("library", "Biblioteca", AppIcons.Library),
    PROFILE("profile", "Perfil", AppIcons.User),
    ;

    val start: String get() = "$route/main"

    val import: String get() = "$route/import"

    fun processing(workId: UUID) = "$route/processing/$workId"

    /** Detalhes abertos DENTRO desta aba (a barra inferior continua nela) */
    fun details(bookId: String) = "$route/details/${Uri.encode(bookId)}" // id com "/" ou "?" não quebra a rota
}

/*
 * Esqueleto do app depois do onboarding: barra inferior + área das abas.
 * Cada aba é um grupo com a sua própria pilha (Início → Detalhes,
 * Biblioteca → Detalhes). Navigation Compose cuida do botão voltar:
 * nos Detalhes, volta para a lista; em outra aba, volta ao Início;
 * no Início, fecha o app.
 */
@Composable
fun MainScaffold(vm: AppViewModel) {
    val c = HubWiseTheme.colors
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination
    val snackbar = remember { SnackbarHostState() }

    // avisos do ViewModel viram snackbar (um de cada vez)
    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
        }
    }

    // Player em tela cheia: rota própria, por cima das abas (sem barra inferior)
    val onPlayer = current?.route?.startsWith(PLAYER_ROUTE) == true
    fun openPlayer() {
        if (!onPlayer) nav.navigate(PLAYER_ROUTE) { launchSingleTop = true }
    }

    fun open(tab: Tab) {
        val alreadyHere = current?.hierarchy?.any { it.route == tab.route } == true
        if (alreadyHere) {
            // tocar na aba em que já estou volta para o começo dela
            nav.popBackStack(tab.start, inclusive = false)
            return
        }
        nav.navigate(tab.route) {
            // a pilha guarda só o Início + a aba atual
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = c.bg,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(data, containerColor = c.surface3, contentColor = c.text, shape = RoundedCornerShape(12.dp))
            }
        },
        bottomBar = {
          if (!onPlayer) Column {
            // A5 · mini player acima do menu; tocar nele abre o Player
            MiniPlayer(vm, onOpen = { openPlayer() })
            NavigationBar(containerColor = c.surface, tonalElevation = 0.dp) {
                Tab.entries.forEach { tab ->
                    val selected = current?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { open(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.accent,
                            selectedTextColor = c.text,
                            indicatorColor = c.primarySoft,
                            unselectedIconColor = c.text3,
                            unselectedTextColor = c.text3,
                        ),
                    )
                }
            }
          }
        },
    ) { inner ->
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.padding(inner).consumeWindowInsets(inner)) {
            val toPlayer = { openPlayer() }
            navigation(startDestination = Tab.HOME.start, route = Tab.HOME.route) {
                composable(Tab.HOME.start) {
                    HomeScreen(
                        vm,
                        onOpenDetails = { nav.navigate(Tab.HOME.details(it)) },
                        onOpenLibrary = { open(Tab.LIBRARY) },
                        onListened = toPlayer,
                        onImport = { nav.navigate(Tab.HOME.import) },
                    )
                }
                detailsRoute(Tab.HOME, nav, vm, toPlayer)
                importRoutes(Tab.HOME, nav, vm, toPlayer)
            }
            navigation(startDestination = Tab.LIBRARY.start, route = Tab.LIBRARY.route) {
                composable(Tab.LIBRARY.start) {
                    LibraryScreen(
                        vm,
                        onOpenDetails = { nav.navigate(Tab.LIBRARY.details(it)) },
                        onListened = toPlayer,
                        onImport = { nav.navigate(Tab.LIBRARY.import) },
                    )
                }
                detailsRoute(Tab.LIBRARY, nav, vm, toPlayer)
                importRoutes(Tab.LIBRARY, nav, vm, toPlayer)
            }
            navigation(startDestination = Tab.PROFILE.start, route = Tab.PROFILE.route) {
                composable(Tab.PROFILE.start) {
                    ProfileTab(
                        vm,
                        onOpenPronunciation = { nav.navigate("profile/pronuncia") },
                        onOpenNarration = { nav.navigate("profile/narracao") },
                        onOpenAbout = { nav.navigate("profile/sobre") },
                    )
                }
                composable("profile/pronuncia") { com.hubwise.books.ui.profile.PronunciationScreen(vm, onBack = { nav.popBackStack() }) }
                composable("profile/narracao") { com.hubwise.books.ui.profile.DefaultNarrationScreen(vm, onBack = { nav.popBackStack() }) }
                composable("profile/sobre") {
                    com.hubwise.books.ui.profile.AboutScreen(onBack = { nav.popBackStack() }, onOpenLicenses = { nav.navigate("profile/licencas") })
                }
                composable("profile/licencas") {
                    com.hubwise.books.ui.profile.LicensesScreen(onBack = { nav.popBackStack() }, onOpenLicense = { nav.navigate("profile/licenca/$it") })
                }
                composable("profile/licenca/{i}", arguments = listOf(navArgument("i") { type = NavType.IntType })) { e ->
                    com.hubwise.books.ui.profile.LicenseScreen(e.arguments?.getInt("i") ?: 0, onBack = { nav.popBackStack() })
                }
            }
            // UX 2.0 · D1: Player em tela cheia; os Detalhes abertos dele ficam por cima, e voltar retorna ao Player
            composable(PLAYER_ROUTE) {
                PlayerScreen(
                    vm,
                    onClose = { nav.popBackStack() },
                    onOpenLibrary = {
                        // sai do Player direto para o começo da Biblioteca (não para uma tela antiga dela)
                        nav.navigate(Tab.LIBRARY.route) {
                            popUpTo(nav.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onOpenDetails = { nav.navigate("$PLAYER_ROUTE/details/${Uri.encode(it)}") },
                )
            }
            composable(
                "$PLAYER_ROUTE/details/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
            ) { entry ->
                DetailsScreen(
                    vm,
                    bookId = entry.arguments?.getString("bookId").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onListened = { nav.popBackStack(PLAYER_ROUTE, inclusive = false) },
                )
            }
        }
    }
}

/*
 * Importar → Processando dentro de uma aba. A tela de Processando
 * SUBSTITUI a de Importar na pilha: voltar leva para onde o usuário
 * começou, não para uma etapa já concluída (T47).
 */
private fun NavGraphBuilder.importRoutes(tab: Tab, nav: NavHostController, vm: AppViewModel, toPlayer: () -> Unit) {
    composable(tab.import) {
        ImportScreen(
            vm,
            onBack = { nav.popBackStack() },
            onStarted = { id -> nav.navigate(tab.processing(id)) { popUpTo(tab.import) { inclusive = true } } },
            onOpenDetails = { nav.navigate(tab.details(it)) },
        )
    }
    composable(
        "${tab.route}/processing/{workId}",
        arguments = listOf(navArgument("workId") { type = NavType.StringType }),
    ) { entry ->
        val id = runCatching { UUID.fromString(entry.arguments?.getString("workId")) }.getOrNull()
        if (id == null) {
            // navegar fora da composição (nunca durante o desenho da tela)
            LaunchedEffect(Unit) { nav.popBackStack() }
            return@composable
        }
        val route = "${tab.route}/processing/{workId}"
        ProcessingScreen(
            vm,
            workId = id,
            onClose = { nav.popBackStack() },
            onChooseAnother = { nav.navigate(tab.import) { popUpTo(route) { inclusive = true } } },
            onOpenDetails = { bookId -> nav.navigate(tab.details(bookId)) { popUpTo(route) { inclusive = true } } },
            onListened = {
                nav.popBackStack(route, inclusive = true)
                toPlayer()
            },
        )
    }
}

/** Rota de Detalhes dentro de uma aba: "<aba>/details/{bookId}" */
private fun NavGraphBuilder.detailsRoute(tab: Tab, nav: NavHostController, vm: AppViewModel, toPlayer: () -> Unit) {
    composable(
        "${tab.route}/details/{bookId}",
        arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
    ) { entry ->
        DetailsScreen(
            vm,
            bookId = entry.arguments?.getString("bookId").orEmpty(),
            onBack = { nav.popBackStack() },
            onListened = toPlayer,
        )
    }
}

const val PLAYER_ROUTE = "player"
