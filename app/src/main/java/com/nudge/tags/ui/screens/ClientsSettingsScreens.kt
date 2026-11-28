package com.nudge.tags.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.ui.components.*
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T

private class Row3(val id: String, val name: String, val count: Int)

@Composable
fun ClientsScreen(vm: AppVm) {
    val p = LocalPal.current
    val db by vm.db.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf<Row3?>(null) }
    val rows = if (tab == 0) db.clients.map { c -> Row3(c.id, c.name, db.chips.count { it.clientId == c.id }) }
    else db.categories.map { c -> Row3(c.id, c.name, db.chips.count { it.categoryId == c.id }) }

    Screen("Clientes", "Agrupá los chips por cliente o por categoría.") {
        Choices(listOf("Clientes", "Categorías"), tab, { tab = it; name = "" })
        Panel {
            Field(if (tab == 0) "Nuevo cliente" else "Nueva categoría", name, { name = it }, placeholder = "Nombre…")
            Btn("Agregar", { if (tab == 0) vm.saveClient(null, name) else vm.saveCategory(null, name); name = "" }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
        if (rows.isEmpty()) Empty(text = if (tab == 0) "Todavía no hay clientes." else "Todavía no hay categorías.")
        rows.forEach { r ->
            Panel(pad = 16.dp, onClick = { edit = r }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(r.name, style = T.bodyM, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Badge("${r.count} chips")
                }
            }
        }
    }
    edit?.let { r ->
        var t by remember(r.id) { mutableStateOf(r.name) }
        var del by remember(r.id) { mutableStateOf(false) }
        AppDialog({ edit = null }) {
            Text(if (tab == 0) "Editar cliente" else "Editar categoría", style = T.h2, color = p.text)
            Field("Nombre", t, { t = it })
            Btn("Guardar", { if (tab == 0) vm.saveClient(r.id, t) else vm.saveCategory(r.id, t); edit = null }, Modifier.fillMaxWidth(), enabled = t.isNotBlank())
            Btn(if (del) "Confirmar: eliminar" else "Eliminar", { if (del) { if (tab == 0) vm.deleteClient(r.id) else vm.deleteCategory(r.id); edit = null } else del = true }, Modifier.fillMaxWidth(), primary = false)
            if (del) Text("Sus chips quedan sin ${if (tab == 0) "cliente" else "categoría"}; no se borran.", style = T.small, color = p.muted)
        }
    }
}

@Composable
fun SettingsScreen(vm: AppVm, share: (String) -> Unit) {
    val p = LocalPal.current
    val modes = listOf("system", "dark", "light")
    Screen("Ajustes") {
        Panel {
            SectionTitle("Apariencia")
            Choices(listOf("Sistema", "Oscuro", "Claro"), modes.indexOf(vm.theme).coerceAtLeast(0), { vm.applyTheme(modes[it]) })
        }
        Panel {
            SectionTitle("Nudge Manager")
            Field("URL base del servidor", vm.managerUrl, vm::setManager, placeholder = "https://manager.tudominio.com…", keyboard = KeyboardType.Uri)
            Text("Las plantillas de grabado arman los enlaces con esta dirección. La sincronización con Nudge Manager se conecta en la próxima versión.", style = T.small, color = p.muted)
        }
        Panel {
            SectionTitle("Seguridad de la app")
            Toggle(
                "Bloquear la app",
                if (vm.deviceSecure) "Pide el PIN, patrón o huella del celular al abrirla y tras 30 s en segundo plano. Oculta la app en recientes y bloquea capturas."
                else "Primero configurá un bloqueo de pantalla en el celular.",
                vm.lockEnabled, enabled = vm.deviceSecure,
            ) { vm.setLock(it) }
        }
        Panel {
            SectionTitle("Datos")
            Btn("Exportar inventario", { share(vm.exportCsv()) }, Modifier.fillMaxWidth(), primary = false, icon = Icons.Default.Share)
            Text("El export no incluye contraseñas. Las claves se guardan cifradas en este celular.", style = T.small, color = p.muted)
        }
        Panel {
            SectionTitle("Acerca de")
            NudgeLogo(height = 36.dp)
            Text("Nudge Tags 0.1.0", style = T.bodyM, color = p.text)
            Text("Leer y grabar: cualquier chip NDEF. Contraseña y bloqueo: NTAG213, NTAG215 y NTAG216.", style = T.small, color = p.muted)
        }
    }
}
