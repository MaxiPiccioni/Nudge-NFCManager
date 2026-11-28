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

/** Paleta "Dimension": canvas casi negro, vidrio esmerilado al 10 %, hairlines y un único acento violeta (solo en degradé). */
@Immutable
data class Pal(
    val canvas: Color, val surface: Color, val glass: Color,
    val text: Color, val muted: Color, val faint: Color, val line: Color,
    val cta: Color, val onCta: Color, val dark: Boolean,
)

private val DarkPal = Pal(
    canvas = Color(0xFF0A0A0A), surface = Color(0xFF161616), glass = Color(0x1AD4D4D4),
    text = Color(0xFFEDEDED), muted = Color(0xFFC2C2C2), faint = Color(0xFF8E8E8E), line = Color(0x33E5E5E5),
    cta = Color(0xFFFFFFFF), onCta = Color(0xFF161616), dark = true,
)
private val LightPal = Pal(
    canvas = Color(0xFFF6F6F6), surface = Color(0xFFFFFFFF), glass = Color(0x0D000000),
    text = Color(0xFF161616), muted = Color(0xFF4F4F4F), faint = Color(0xFF6B6B6B), line = Color(0x26000000),
    cta = Color(0xFF161616), onCta = Color(0xFFFFFFFF), dark = false,
)

val Violet = Color(0x906B62F2) // #6b62f2 al 0.565 de alpha: solo para washes, nunca relleno sólido
val Amber = Color(0xFFB85C1E)
val Coral = Color(0xFFC2473F)
val Cobalt = Color(0xFF2B3FB8)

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
