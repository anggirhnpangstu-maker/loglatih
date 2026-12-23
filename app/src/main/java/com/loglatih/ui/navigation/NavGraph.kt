package com.loglatih.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.ui.components.pressable
import com.loglatih.ui.screens.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel

object Routes {
    const val HOME = "home"
    const val SESSION = "session"
    const val PICKER = "picker"
    const val CALC = "calc"
    const val PROGRESS = "progress"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
}

private val tabs = listOf(
    Triple("Beranda", Routes.HOME, 0),
    Triple("Sesi", Routes.SESSION, 1),
    Triple("Progres", Routes.PROGRESS, 2),
    Triple("Profil", Routes.PROFILE, 3),
    Triple("Atur", Routes.SETTINGS, 4)
)
private val tabRoutes = tabs.map { it.second }.toSet()

private fun tabIndex(route: String) = when (route) {
    Routes.HOME -> 0
    Routes.SESSION, Routes.PICKER, Routes.CALC -> 1
    Routes.PROGRESS, Routes.HISTORY -> 2
    Routes.PROFILE -> 3
    Routes.SETTINGS -> 4
    else -> 0
}

/**
 * Akar aplikasi: tampilan pemuatan, layar masuk/daftar, atau cangkang utama.
 * Perpindahan layar memakai keadaan sederhana (bukan Navigation Compose) agar tombol
 * Beranda selalu bisa dipakai dari layar mana pun.
 */
@Composable
fun AppRoot(vm: MainViewModel, st: AppState) {
    if (!st.loaded) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    } else if (st.serverError != null || st.showServer) {
        ServerScreen(vm, st)
    } else if (st.currentUser == null) {
        AuthScreen(vm, st)
    } else {
        Box(Modifier.fillMaxSize()) {
            MainShell(vm, st)
            st.syncError?.let { msg ->
                // Banner kecil bila penyimpanan ke server gagal. Ketuk untuk menutup.
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp)
                        .clip(RoundedCornerShape(14.dp)).clickable { vm.clearSyncError() },
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        msg + " (ketuk untuk menutup)",
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MainShell(vm: MainViewModel, st: AppState) {
    var route by rememberSaveable { mutableStateOf(Routes.HOME) }
    var back by rememberSaveable { mutableStateOf(Routes.HOME) }
    val go: (String) -> Unit = { target ->
        if (target != route) {
            back = route
            route = target
        }
    }
    BackHandler(enabled = route != Routes.HOME) {
        route = if (route in tabRoutes) Routes.HOME else back
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { BottomBar(route, go) }
    ) { pad ->
        AnimatedContent(
            targetState = route,
            modifier = Modifier.padding(pad).statusBarsPadding(),
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 }) togetherWith fadeOut(tween(120)) },
            label = "screen"
        ) { r ->
            when (r) {
                Routes.HOME -> HomeScreen(st, onStartExercise = { id -> vm.startWith(id); go(Routes.SESSION) }, onNavigate = go)
                Routes.SESSION -> SessionScreen(vm, st, onPick = { go(Routes.PICKER) }, onFinished = { go(Routes.HOME) }, onSettings = { go(Routes.SETTINGS) })
                Routes.PICKER -> PickerScreen(vm, st, onStart = { go(Routes.SESSION) })
                Routes.CALC -> CalcScreen()
                Routes.PROGRESS -> ProgressScreen(st, onHistory = { go(Routes.HISTORY) })
                Routes.HISTORY -> HistoryScreen(st)
                Routes.PROFILE -> ProfileScreen(vm, st, onSettings = { go(Routes.SETTINGS) }, onHistory = { go(Routes.HISTORY) })
                else -> SettingsScreen(vm, st)
            }
        }
    }
}

@Composable
private fun BottomBar(route: String, onSelect: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val active = tabIndex(route)
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)).background(cs.surface).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (label, r, idx) ->
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .pressable { onSelect(r) }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (idx == active) cs.primary else cs.surface),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (idx == active) cs.onPrimary else cs.onSurfaceVariant)
            }
        }
    }
}
