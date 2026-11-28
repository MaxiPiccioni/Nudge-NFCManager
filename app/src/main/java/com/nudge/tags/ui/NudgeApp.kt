package com.nudge.tags.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.ui.components.FloatingNav
import com.nudge.tags.ui.components.LockScreen
import com.nudge.tags.ui.components.ScanSheet
import com.nudge.tags.ui.screens.*
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.NudgeTheme
import com.nudge.tags.ui.theme.ms

/** depth 0 = pestañas con barra flotante; depth 1 = pantallas de función con botón volver. */
enum class Route(val depth: Int) { Home(0), Library(0), Clients(0), Settings(0), Read(1), Write(1), Security(1) }

private val tabs = listOf(
    Route.Home to ("Inicio" to Icons.Default.Home),
    Route.Library to ("Chips" to Icons.Default.List),
    Route.Clients to ("Clientes" to Icons.Default.Person),
    Route.Settings to ("Ajustes" to Icons.Default.Settings),
)

@Composable
fun NudgeApp(vm: AppVm, openNfcSettings: () -> Unit, unlock: () -> Unit, share: (String) -> Unit) {
    NudgeTheme(vm.theme) {
        val p = LocalPal.current
        var route by rememberSaveable { mutableStateOf(Route.Home) }
        var secTab by rememberSaveable { mutableIntStateOf(0) }
        val d = ms(240)

        BackHandler(route.depth > 0) { route = Route.Home }
        BackHandler(vm.pending != null || vm.outcome != null) { vm.dismiss() }

        Box(Modifier.fillMaxSize().background(p.canvas)) {
            AnimatedContent(
                route, Modifier.fillMaxSize(), label = "route",
                transitionSpec = {
                    when {
                        targetState.depth > initialState.depth -> (slideInHorizontally(tween(d)) { it / 6 } + fadeIn(tween(d))) togetherWith fadeOut(tween(d / 2))
                        targetState.depth < initialState.depth -> fadeIn(tween(d)) togetherWith (slideOutHorizontally(tween(d)) { it / 6 } + fadeOut(tween(d)))
                        else -> fadeIn(tween(d)) togetherWith fadeOut(tween(d / 2))
                    }
                },
            ) { r ->
                val back = { route = Route.Home }
                when (r) {
                    Route.Home -> HomeScreen(vm, { to, tab -> secTab = tab; route = to }, openNfcSettings)
                    Route.Library -> LibraryScreen(vm, share)
                    Route.Clients -> ClientsScreen(vm)
                    Route.Settings -> SettingsScreen(vm, share)
                    Route.Read -> ReadScreen(vm, back)
                    Route.Write -> WriteScreen(vm, back)
                    Route.Security -> SecurityScreen(vm, secTab, { secTab = it }, back)
                }
            }
            AnimatedVisibility(
                route.depth == 0, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
                enter = slideInVertically(tween(d)) { it } + fadeIn(tween(d)), exit = slideOutVertically(tween(d)) { it } + fadeOut(tween(d)),
            ) {
                FloatingNav(tabs.map { it.second }, tabs.indexOfFirst { it.first == route }.coerceAtLeast(0), { route = tabs[it].first })
            }
            ScanSheet(vm)
            LockScreen(vm, unlock)
        }
    }
}
