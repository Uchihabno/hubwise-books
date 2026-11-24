package com.hubwise.books.ui.main

import androidx.compose.foundation.layout.padding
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
import com.hubwise.books.ui.AppViewModel
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.theme.HubWiseTheme

/** As 4 abas da barra inferior (BottomNav.tsx). */
enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Início", AppIcons.House),
    LIBRARY("library", "Biblioteca", AppIcons.Library),
    PLAYER("player", "Player", AppIcons.Headphones),
    PROFILE("profile", "Perfil", AppIcons.User),
}

/*
 * Esqueleto do app depois do onboarding: barra inferior + área das abas.
 * Navigation Compose cuida da pilha e do botão voltar do sistema:
 * em outra aba, voltar leva ao Início; no Início, fecha o app.
 */
@Composable
fun MainScaffold(vm: AppViewModel) {
    val c = HubWiseTheme.colors
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination

    fun open(tab: Tab) {
        nav.navigate(tab.route) {
            // a pilha guarda só o Início + a aba atual
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = c.bg,
        bottomBar = {
            NavigationBar(containerColor = c.surface, tonalElevation = 0.dp) {
                Tab.entries.forEach { tab ->
                    val selected = current?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { open(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.primary,
                            selectedTextColor = c.text,
                            indicatorColor = c.primarySoft,
                            unselectedIconColor = c.text3,
                            unselectedTextColor = c.text3,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.padding(inner)) {
            composable(Tab.HOME.route) { HomeTab(vm, onOpenLibrary = { open(Tab.LIBRARY) }) }
            composable(Tab.LIBRARY.route) { LibraryTab(vm) }
            composable(Tab.PLAYER.route) { PlayerTab(onOpenLibrary = { open(Tab.LIBRARY) }) }
            composable(Tab.PROFILE.route) { ProfileTab(vm) }
        }
    }
}

