package com.nudge.tags.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Paleta "Dimension" en azules de marca: canvas azul noche, vidrio esmerilado, hairlines azules; el azul del logo es el relleno de acción. */
@Immutable
data class Pal(
    val canvas: Color, val surface: Color, val glass: Color,
    val text: Color, val muted: Color, val faint: Color, val line: Color,
    val cta: Color, val onCta: Color, val dark: Boolean,
)

private val DarkPal = Pal(
    canvas = Color(0xFF050B1F), surface = Color(0xFF0C1738), glass = Color(0x1F4D7CFF),
    text = Color(0xFFEAF0FF), muted = Color(0xFFB4C3EC), faint = Color(0xFF8093C4), line = Color(0x407FA0FF),
    cta = Color(0xFF004AFD), onCta = Color(0xFFFFFFFF), dark = true,
)
private val LightPal = Pal(
    canvas = Color(0xFFF2F6FF), surface = Color(0xFFFFFFFF), glass = Color(0x0F004AFD),
    text = Color(0xFF0A1633), muted = Color(0xFF3D4F7A), faint = Color(0xFF5A6C99), line = Color(0x29004AFD),
    cta = Color(0xFF004AFD), onCta = Color(0xFFFFFFFF), dark = false,
)

/** Azul de marca (#004AFD, el del logo) y sus vecinos: el degradé del hero y el brillo de escaneo. */
val Glow = Color(0x903D8BFF)
val Deep = Color(0xFF0A2A8A)
val Brand = Color(0xFF004AFD)
val Sky = Color(0xFF2C6BFF)

val LocalPal = compositionLocalOf { DarkPal }
val LocalReduce = staticCompositionLocalOf { false }

/** Duración de animación que respeta "Quitar animaciones" del sistema. */
@Composable fun ms(n: Int) = if (LocalReduce.current) 0 else n

@Composable
fun NudgeTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val t = if (dark) DarkPal else LightPal
    val ctx = LocalContext.current
    val reduce = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val spec = tween<Color>(if (reduce) 0 else 350)
    // El cambio claro/oscuro se interpola color por color.
    val p = Pal(
        animateColorAsState(t.canvas, spec, label = "canvas").value,
        animateColorAsState(t.surface, spec, label = "surface").value,
        animateColorAsState(t.glass, spec, label = "glass").value,
        animateColorAsState(t.text, spec, label = "text").value,
        animateColorAsState(t.muted, spec, label = "muted").value,
        animateColorAsState(t.faint, spec, label = "faint").value,
        animateColorAsState(t.line, spec, label = "line").value,
        animateColorAsState(t.cta, spec, label = "cta").value,
        animateColorAsState(t.onCta, spec, label = "onCta").value,
        dark,
    )
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        WindowCompat.getInsetsController(w, view).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
    }
    val scheme = if (dark) darkColorScheme(primary = p.cta, onPrimary = p.onCta, background = p.canvas, surface = p.surface, onSurface = p.text)
    else lightColorScheme(primary = p.cta, onPrimary = p.onCta, background = p.canvas, surface = p.surface, onSurface = p.text)
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPal provides p, LocalReduce provides reduce, content = content)
    }
}
