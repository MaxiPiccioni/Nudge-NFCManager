package com.nudge.tags.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nudge.tags.data.Category
import com.nudge.tags.data.Chip
import com.nudge.tags.data.Client
import com.nudge.tags.nfc.TagInfo
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T
import com.nudge.tags.ui.theme.ms
import java.text.DateFormat
import java.util.Date

/** Tile rectangular: una función = un bloque. */
@Composable
fun Tile(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Panel(modifier.heightIn(min = 140.dp), onClick = onClick) {
        Box(Modifier.size(40.dp).border(1.dp, p.line, R10), Alignment.Center) { Ico(icon, null) }
        Spacer(Modifier.weight(1f, fill = false).height(8.dp))
        Text(title, style = T.bodyM, color = p.text)
        Text(sub, style = T.small, color = p.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Ficha técnica de un chip: UID, tipo, capacidad (barra animada), contenido y estado. */
@Composable
fun TagCard(i: TagInfo) {
    val p = LocalPal.current
    val frac by animateFloatAsState(if (i.capacity == 0) 0f else (i.used.toFloat() / i.capacity).coerceIn(0f, 1f), tween(ms(500)), label = "cap")
    Panel {
        KeyVal("UID", i.uid)
        KeyVal("Tipo", i.type)
        KeyVal("Contenido", i.content)
        if (i.mirror != com.nudge.tags.nfc.Mirror.NONE) KeyVal("Datos en vivo", i.mirror.label)
        i.touches?.let { KeyVal("Toques", it.toString()) }
        if (i.capacity > 0) {
            KeyVal("Memoria", "${i.used} de ${i.capacity} bytes")
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(2.dp)).background(p.glass)) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(p.text))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(if (i.protectedByPwd) "Con contraseña" else "Sin contraseña")
            Badge(if (i.locked) "Bloqueado" else "Editable")
        }
    }
}

/** Fila de inventario. */
@Composable
fun ChipRow(c: Chip, clients: List<Client>, cats: List<Category>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Panel(modifier, pad = 16.dp, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(c.label, style = T.bodyM, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(c.content.ifBlank { "Sin contenido" }, style = T.small, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(c.uid, style = T.cap, color = p.faint, maxLines = 1)
                val tags = listOfNotNull(clients.find { it.id == c.clientId }?.name, cats.find { it.id == c.categoryId }?.name)
                if (tags.isNotEmpty()) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { tags.forEach { Badge(it) } }
            }
            if (c.protectedByPwd || c.locked) Ico(Icons.Default.Lock, if (c.locked) "Bloqueado" else "Con contraseña", p.muted, 18.dp)
        }
    }
}

@Composable
fun Empty(icon: ImageVector = Icons.Default.Warning, text: String) {
    val p = LocalPal.current
    Panel { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Ico(icon, null, p.faint); Text(text, style = T.small, color = p.muted, modifier = Modifier.weight(1f)) } }
}
