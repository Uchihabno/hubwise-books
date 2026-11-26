package com.hubwise.books.ui.main

import android.net.Uri
import com.hubwise.books.ui.importer.ImportScreen
import com.hubwise.books.ui.narration.NarrationScreen
import com.hubwise.books.ui.importer.ProcessingScreen
import java.util.UUID
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.hubwise.books.ui.player.MiniPlayer
import com.hubwise.books.ui.player.PlayerTab
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

/** As 4 abas da barra inferior (BottomNav.tsx). `route` é o grupo da aba; `start`, a tela inicial dela. */
enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Início", AppIcons.House),
    LIBRARY("library", "Biblioteca", AppIcons.Library),
    PLAYER("player", "Player", AppIcons.Headphones),
    PROFILE("profile", "Perfil", AppIcons.User),
    ;

    val start: String get() = "$route/main"

    val import: String get() = "$route/import"

    fun processing(workId: UUID) = "$route/processing/$workId"

    fun narration(bookId: String) = "$route/narration/${Uri.encode(bookId)}"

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
          Column {
            // A5 · mini player acima do menu, em todas as abas menos no Player
            val onPlayer = current?.hierarchy?.any { it.route == Tab.PLAYER.route } == true
            if (!onPlayer) MiniPlayer(vm, onOpen = { open(Tab.PLAYER) })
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
            val toPlayer = { open(Tab.PLAYER) }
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
                narrationRoute(Tab.HOME, nav, vm)
                importRoutes(Tab.HOME, nav, vm, toPlayer)
            }
            navigation(startDestination = Tab.LIBRARY.start, route = Tab.LIBRARY.route) {
                composable(Tab.LIBRARY.start) {
                    LibraryScreen(
                        vm,
                        onOpenDetails = { nav.navigate(Tab.LIBRARY.details(it)) },
                        onListened = toPlayer,
                        onImport = { nav.navigate(Tab.LIBRARY.import) },
                        onNarration = { nav.navigate(Tab.LIBRARY.narration(it)) },
                    )
                }
                detailsRoute(Tab.LIBRARY, nav, vm, toPlayer)
                narrationRoute(Tab.LIBRARY, nav, vm)
                importRoutes(Tab.LIBRARY, nav, vm, toPlayer)
            }
            navigation(startDestination = Tab.PLAYER.start, route = Tab.PLAYER.route) {
                composable(Tab.PLAYER.start) {
                    PlayerTab(vm, onOpenLibrary = { open(Tab.LIBRARY) }, onOpenDetails = { nav.navigate(Tab.PLAYER.details(it)) })
                }
                detailsRoute(Tab.PLAYER, nav, vm, toPlayer)
                narrationRoute(Tab.PLAYER, nav, vm)
            }
            navigation(startDestination = Tab.PROFILE.start, route = Tab.PROFILE.route) {
                composable(Tab.PROFILE.start) { ProfileTab(vm, onOpenPronunciation = { nav.navigate("profile/pronuncia") }) }
                composable("profile/pronuncia") { com.hubwise.books.ui.profile.PronunciationScreen(vm, onBack = { nav.popBackStack() }) }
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
            onNarration = { bookId -> nav.navigate(tab.narration(bookId)) { popUpTo(route) { inclusive = true } } },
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
            onNarration = { nav.navigate(tab.narration(it)) },
        )
    }
}

/** Narração dentro de uma aba: "<aba>/narration/{bookId}" */
private fun NavGraphBuilder.narrationRoute(tab: Tab, nav: NavHostController, vm: AppViewModel) {
    composable(
        "${tab.route}/narration/{bookId}",
        arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
    ) { entry ->
        NarrationScreen(vm, bookId = entry.arguments?.getString("bookId").orEmpty(), onBack = { nav.popBackStack() })
    }
}
