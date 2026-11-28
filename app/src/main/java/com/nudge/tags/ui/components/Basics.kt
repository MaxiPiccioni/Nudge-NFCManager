package com.nudge.tags.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.LocalReduce
import com.nudge.tags.ui.theme.T

val R10 = RoundedCornerShape(10.dp)
val R24 = RoundedCornerShape(24.dp)
val Pill = RoundedCornerShape(50)

/** Clic con micro-escala al presionar (solo transform, respeta "quitar animaciones"). */
@Composable
fun Modifier.tap(shape: Shape, onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val reduce = LocalReduce.current
    val s by animateFloatAsState(if (down && !reduce) 0.97f else 1f, spring(stiffness = 700f), label = "press")
    return graphicsLayer { scaleX = s; scaleY = s }
        .clip(shape)
        .clickable(src, LocalIndication.current, enabled = enabled, role = role, onClick = onClick)
}

@Composable
fun Ico(v: ImageVector, desc: String? = null, tint: Color = LocalPal.current.text, size: Dp = 20.dp, modifier: Modifier = Modifier) =
    Icon(v, desc, modifier.size(size), tint)

/** Panel de vidrio: relleno translúcido al 10 %, borde hairline, sin sombra. */
@Composable
fun Panel(
    modifier: Modifier = Modifier, pad: Dp = 20.dp, onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPal.current
    Column(
        modifier.clip(R24).background(p.glass).border(1.dp, p.line, R24)
            .let { if (onClick != null) it.tap(R24, onClick) else it }
            .padding(pad),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Botón píldora. primary = relleno blanco/negro invertido; si no, fantasma con hairline. rect = radio 10 en vez de píldora. */
@Composable
fun Btn(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = true, enabled: Boolean = true, rect: Boolean = false, icon: ImageVector? = null,
) {
    val p = LocalPal.current
    val shape = if (rect) R10 else Pill
    val fg = if (primary) p.onCta else p.text
    Row(
        modifier.heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.4f)
            .background(if (primary) p.cta else Color.Transparent, shape)
            .let { if (primary) it else it.border(1.dp, p.line, shape) }
            .tap(shape, onClick, enabled)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Ico(icon, null, fg, 18.dp); Spacer(Modifier.width(8.dp)) }
        Text(text, style = T.bodyM, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Badge(text: String) {
    val p = LocalPal.current
    Text(text, style = T.cap, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.border(1.dp, p.line, Pill).padding(horizontal = 10.dp, vertical = 2.dp))
}

/** Selector de una opción, píldoras con scroll horizontal. */
@Composable
fun Choices(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) p.cta else Color.Transparent, label = "chipBg")
            val fg by animateColorAsState(if (sel) p.onCta else p.text, label = "chipFg")
            Text(
                o, style = T.small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = fg, maxLines = 1,
                modifier = Modifier.heightIn(min = 44.dp).background(bg, Pill).border(1.dp, if (sel) Color.Transparent else p.line, Pill)
                    .tap(Pill, { onSelect(i) }, role = Role.RadioButton).semantics { this.selected = sel }
                    .padding(horizontal = 16.dp).wrapContentHeight(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
fun Field(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    placeholder: String = "", keyboard: KeyboardType = KeyboardType.Text, secret: Boolean = false, multiline: Boolean = false,
) {
    val p = LocalPal.current
    var focus by remember { mutableStateOf(false) }
    val border by animateColorAsState(if (focus) p.text else p.line, label = "fieldBorder")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = T.cap, color = p.muted)
        BasicTextField(
            value, onChange,
            textStyle = T.body.copy(color = p.text), cursorBrush = SolidColor(p.text),
            singleLine = !multiline, minLines = if (multiline) 3 else 1,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else keyboard, autoCorrectEnabled = false),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focus = it.isFocused }.semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R10).background(p.glass).border(1.dp, border, R10).padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = if (multiline) Alignment.TopStart else Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = T.body, color = p.faint)
                    inner()
                }
            },
        )
    }
}

@Composable
fun Toggle(label: String, hint: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).tap(R10, { onChange(!checked) }, enabled, role = Role.Switch).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = T.bodyM, color = p.text)
            if (hint != null) Text(hint, style = T.small, color = p.muted)
        }
        Switch(
            checked, null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onCta, checkedTrackColor = p.cta, checkedBorderColor = p.cta,
                uncheckedThumbColor = p.muted, uncheckedTrackColor = p.glass, uncheckedBorderColor = p.line,
            ),
        )
    }
}

/** Fila clave/valor para fichas de datos. */
@Composable
fun KeyVal(k: String, v: String) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(k, style = T.small, color = p.muted)
        Text(v.ifBlank { "—" }, style = T.small, color = p.text, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

/** Marco de pantalla: título jerárquico, botón volver opcional, contenido con scroll y aire para la barra flotante. */
@Composable
fun Screen(
    title: String, sub: String? = null, onBack: (() -> Unit)? = null, scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPal.current
    Column(
        Modifier.fillMaxSize().imePadding().statusBarsPadding()
            .let { if (scroll) it.verticalScroll(rememberScrollState()) else it }
            .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = if (scroll) 120.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onBack != null) {
                Box(Modifier.size(48.dp).border(1.dp, p.line, R10).tap(R10, onBack), Alignment.Center) { Ico(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            }
            Text(title, style = T.h1, color = p.text, modifier = Modifier.semantics { heading() })
        }
        if (sub != null) Text(sub, style = T.body, color = p.muted)
        content()
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = T.sub, color = LocalPal.current.text, modifier = Modifier.semantics { heading() })
}

@Composable
fun AppDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(R24).background(p.surface).border(1.dp, p.line, R24)
                .verticalScroll(rememberScrollState()).padding(24.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
        )
    }
}

@Composable
fun Confirm(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalPal.current
    AppDialog(onDismiss) {
        Text(title, style = T.h2, color = p.text)
        Text(text, style = T.body, color = p.muted)
        Btn(action, { onConfirm(); onDismiss() }, Modifier.fillMaxWidth())
        Btn("Cancelar", onDismiss, Modifier.fillMaxWidth(), primary = false)
    }
}
