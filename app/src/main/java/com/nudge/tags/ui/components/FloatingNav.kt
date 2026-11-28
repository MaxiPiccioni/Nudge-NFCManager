package com.nudge.tags.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T

/** Nav flotante tipo píldora: superficie Graphite, hairline, margen visible respecto del borde. */
@Composable
fun FloatingNav(items: List<Pair<String, ImageVector>>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Row(
        modifier.background(p.surface.copy(alpha = 0.94f), Pill).border(1.dp, p.line, Pill).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { i, (label, icon) ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) p.glass else Color.Transparent, label = "navBg")
            val fg by animateColorAsState(if (sel) p.text else p.muted, label = "navFg")
            Row(
                Modifier.heightIn(min = 48.dp).background(bg, Pill).let { if (sel) it.border(1.dp, p.line, Pill) else it }
                    .tap(Pill, { onSelect(i) }, role = Role.Tab).semantics { this.selected = sel }
                    .padding(horizontal = 14.dp).animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(icon, if (sel) null else label, fg)
                if (sel) { Spacer(Modifier.width(8.dp)); Text(label, style = T.small, color = fg, maxLines = 1) }
            }
        }
    }
}
