package com.nudge.tags.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.NfcState
import com.nudge.tags.ui.Route
import com.nudge.tags.ui.components.*
import com.nudge.tags.ui.theme.*

@Composable
fun HomeScreen(vm: AppVm, go: (Route, Int) -> Unit, openNfcSettings: () -> Unit) {
    val p = LocalPal.current
    val db by vm.db.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // Hero: único lugar con degradé (azul profundo → azul de marca → celeste).
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                .background(Brush.linearGradient(listOf(Deep, Brand, Sky)))
                .statusBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val on = vm.nfcState == NfcState.On
            val label = when (vm.nfcState) { NfcState.On -> "NFC activado"; NfcState.Off -> "NFC desactivado · Activar"; NfcState.Absent -> "Este celular no tiene NFC" }
            Text(
                label, style = T.small, color = Color.White,
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), Pill)
                    .let { if (vm.nfcState == NfcState.Off) it.tap(Pill, openNfcSettings) else it }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics { heading() }) {
                NudgeLogo(height = 56.dp, white = true)
                Text("Tags", style = T.h2, color = Color.White, modifier = Modifier.padding(bottom = 4.dp))
            }
            Text("Leé, grabá y protegé tus chips. Cada uno queda ordenado por cliente.", style = T.body, color = Color.White.copy(alpha = 0.92f))
            Text("${db.chips.size} chips · ${db.clients.size} clientes", style = T.cap, color = Color.White.copy(alpha = 0.85f))
            Btn("Leer chip", { go(Route.Read, 0) }, enabled = on, icon = Icons.Default.Search)
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TileRow(
                TileDef("Leer", "UID, tipo y contenido", Icons.Default.Search) { go(Route.Read, 0) },
                TileDef("Grabar", "Enlace, WhatsApp, texto…", Icons.Default.Edit) { go(Route.Write, 0) },
            )
            TileRow(
                TileDef("Contraseña", "Protegé la escritura", Icons.Default.Lock) { go(Route.Security, 0) },
                TileDef("Bloquear", "Solo lectura permanente", Icons.Default.Warning) { go(Route.Security, 1) },
            )
            TileRow(
                TileDef("Inventario", "${db.chips.size} chips guardados", Icons.Default.List) { go(Route.Library, 0) },
                TileDef("Clientes", "${db.clients.size} clientes · ${db.categories.size} categorías", Icons.Default.Person) { go(Route.Clients, 0) },
            )
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Últimos chips")
            val recent = db.chips.sortedByDescending { it.updatedAt }.take(3)
            if (recent.isEmpty()) Empty(text = "Todavía no hay chips. Leé o grabá uno y aparece acá.")
            recent.forEach { ChipRow(it, db.clients, db.categories) { go(Route.Library, 0) } }
        }
    }
}

private class TileDef(val title: String, val sub: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val onClick: () -> Unit)

@Composable
private fun TileRow(a: TileDef, b: TileDef) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile(a.title, a.sub, a.icon, Modifier.weight(1f), a.onClick)
        Tile(b.title, b.sub, b.icon, Modifier.weight(1f), b.onClick)
    }
}
