package com.nudge.tags.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T
import com.nudge.tags.ui.theme.ms

/** Cubre toda la app mientras está bloqueada; absorbe los toques para que nada quede accesible debajo. */
@Composable
fun LockScreen(vm: AppVm, unlock: () -> Unit) {
    val p = LocalPal.current
    AnimatedVisibility(vm.locked && vm.lockEnabled, enter = fadeIn(tween(ms(150))), exit = fadeOut(tween(ms(280)))) {
        Column(
            Modifier.fillMaxSize().background(p.canvas).pointerInput(Unit) { detectTapGestures { } }
                .statusBarsPadding().navigationBarsPadding().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NudgeLogo(height = 56.dp)
            Text("Nudge Tags está bloqueada", style = T.h2, color = p.text, textAlign = TextAlign.Center)
            Text("Confirmá con el PIN, patrón o huella de tu celular.", style = T.body, color = p.muted, textAlign = TextAlign.Center)
            Btn("Desbloquear", unlock, Modifier.padding(top = 8.dp), icon = Icons.Default.Lock)
        }
    }
}
