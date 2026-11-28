package com.nudge.tags.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.nfc.Op
import com.nudge.tags.nfc.Outcome
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.LocalReduce
import com.nudge.tags.ui.theme.T
import com.nudge.tags.ui.theme.Violet
import com.nudge.tags.ui.theme.ms

private fun title(op: Op?, vm: AppVm): String {
    val batch = vm.batch
    val n = vm.counter
    return when (op) {
    Op.Read -> "Leer chip"
    is Op.Write -> if (batch) "Grabar en lote · chip $n" else "Grabar chip"
    is Op.SetPassword -> "Poner contraseña"
    is Op.RemovePassword -> "Quitar contraseña"
    Op.Lock -> "Bloqueo permanente"
    Op.Erase -> "Borrar contenido"
    Op.Copy -> "Copiar chip"
    is Op.Reset -> "Resetear chip"
    is Op.Paste -> if (batch) "Pegar en lote" else "Pegar en chip"
    null -> ""
    }
}

/** Hoja inferior que espera el chip. Muestra el pulso de escaneo, el resultado y las acciones. */
@Composable
fun ScanSheet(vm: AppVm) {
    val p = LocalPal.current
    val show = vm.pending != null || vm.outcome != null
    // Se conserva el último contenido para que la salida animada no parpadee vacía.
    var op by remember { mutableStateOf<Op?>(null) }
    var oc by remember { mutableStateOf<Outcome?>(null) }
    if (show) { op = vm.pending ?: op; oc = vm.outcome }

    AnimatedVisibility(show, enter = fadeIn(tween(ms(180))), exit = fadeOut(tween(ms(160)))) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.animateEnterExit(slideInVertically(tween(ms(260))) { it / 3 } + fadeIn(tween(ms(220))), slideOutVertically(tween(ms(200))) { it / 3 } + fadeOut(tween(ms(160))))
                    .padding(12.dp).navigationBarsPadding().fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(32.dp)).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(title(op, vm), style = T.h2, color = p.text)
                val waiting = vm.pending != null
                if (waiting) Pulse(busy = vm.busy)
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        vm.busy -> Text("Procesando… no muevas el chip.", style = T.body, color = p.muted)
                        waiting -> Text("Acercá el chip a la parte trasera del celular y mantenelo quieto.", style = T.body, color = p.muted)
                    }
                    when (val r = oc) {
                        is Outcome.Ok -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Ico(Icons.Default.Check, null, p.text); Text(r.msg, style = T.bodyM, color = p.text)
                            }
                            if (!waiting) TagCard(r.info)
                        }
                        is Outcome.Fail -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Ico(Icons.Default.Warning, null, p.text); Text(r.msg, style = T.body, color = p.text)
                        }
                        null -> {}
                    }
                }
                if (waiting) Btn(if (vm.batch && (op is Op.Write || op is Op.Paste)) "Terminar lote" else "Cancelar", vm::dismiss, Modifier.fillMaxWidth(), primary = false)
                else {
                    if (oc is Outcome.Fail) Btn("Reintentar", vm::retry, Modifier.fillMaxWidth())
                    Btn(if (oc is Outcome.Ok) "Listo" else "Cerrar", vm::dismiss, Modifier.fillMaxWidth(), primary = oc is Outcome.Ok)
                }
            }
        }
    }
}

/** Anillos que laten + barra "Dusk Violet" que barre horizontalmente (único uso del acento). */
@Composable
private fun Pulse(busy: Boolean) {
    val p = LocalPal.current
    val reduce = LocalReduce.current
    val t = rememberInfiniteTransition(label = "pulse")
    val k by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "k")
    val sweep by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse), label = "sweep")
    val kk = if (reduce) 0.5f else k
    val c = if (reduce) 0.5f else sweep
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(96.dp), Alignment.Center) {
            Box(Modifier.size(96.dp).graphicsLayer { scaleX = 0.6f + 0.4f * kk; scaleY = scaleX; alpha = 1f - kk }.border(1.dp, p.text, RoundedCornerShape(24.dp)))
            Box(Modifier.size(56.dp).border(1.dp, p.line, RoundedCornerShape(16.dp)).background(p.glass, RoundedCornerShape(16.dp)), Alignment.Center) {
                Ico(Icons.Default.Search, null, if (busy) p.faint else p.text, 24.dp)
            }
        }
        val a = (c - 0.25f).coerceIn(0f, 1f)
        val d = (c + 0.25f).coerceIn(0f, 1f)
        Box(
            Modifier.fillMaxWidth().height(2.dp).background(
                Brush.horizontalGradient(colorStops = arrayOf(0f to Color.Transparent, a to Color.Transparent, c to Violet, d to Color.Transparent, 1f to Color.Transparent)),
            ),
        )
    }
}
