package com.nudge.tags.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.data.Chip
import com.nudge.tags.data.Db
import com.nudge.tags.ui.components.*
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T

@Composable
fun LibraryScreen(vm: AppVm, share: (String) -> Unit) {
    val db by vm.db.collectAsState()
    var q by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var cli by rememberSaveable { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf<Chip?>(null) }
    val catOpts = listOf("Todas") + db.categories.map { it.name }
    val cliOpts = listOf("Todos") + db.clients.map { it.name }
    val ca = cat.coerceIn(0, catOpts.lastIndex)
    val cl = cli.coerceIn(0, cliOpts.lastIndex)
    val list = db.chips.filter { c ->
        (ca == 0 || c.categoryId == db.categories[ca - 1].id) &&
            (cl == 0 || c.clientId == db.clients[cl - 1].id) &&
            listOf(c.label, c.uid, c.content, db.clients.find { it.id == c.clientId }?.name ?: "").any { it.contains(q.trim(), ignoreCase = true) }
    }.sortedByDescending { it.updatedAt }

    Screen("Inventario", "${db.chips.size} chips guardados", scroll = false) {
        Field("Buscar", q, { q = it }, placeholder = "Nombre, cliente, UID…")
        Choices(cliOpts, cl, { cli = it })
        Choices(catOpts, ca, { cat = it })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item { Empty(text = if (db.chips.isEmpty()) "Todavía no hay chips. Leé o grabá uno para empezar." else "Ningún chip coincide con el filtro.") }
            items(list, key = { it.uid }) { c -> ChipRow(c, db.clients, db.categories, Modifier.animateItem()) { edit = c } }
            if (db.chips.isNotEmpty()) item { Btn("Exportar inventario", { share(vm.exportCsv()) }, primary = false, icon = Icons.Default.Share) }
        }
    }
    edit?.let { ChipEditor(vm, db, it) { edit = null } }
}

@Composable
private fun ChipEditor(vm: AppVm, db: Db, chip: Chip, close: () -> Unit) {
    val p = LocalPal.current
    var label by remember { mutableStateOf(chip.label) }
    var cl by remember { mutableIntStateOf(db.clients.indexOfFirst { it.id == chip.clientId } + 1) }
    var ca by remember { mutableIntStateOf(db.categories.indexOfFirst { it.id == chip.categoryId } + 1) }
    var show by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    AppDialog(close) {
        Text("Editar chip", style = T.h2, color = p.text)
        Text(chip.uid, style = T.cap, color = p.faint)
        Field("Nombre", label, { label = it })
        Text("Cliente", style = T.cap, color = p.muted)
        Choices(listOf("Sin cliente") + db.clients.map { it.name }, cl, { cl = it })
        Text("Categoría", style = T.cap, color = p.muted)
        Choices(listOf("Sin categoría") + db.categories.map { it.name }, ca, { ca = it })
        if (chip.protectedByPwd) {
            val pw = vm.savedPassword(chip)
            KeyVal("Contraseña guardada", if (pw == null) "No guardada" else if (show) pw else "••••••")
            if (pw != null) Btn(if (show) "Ocultar" else "Mostrar contraseña", { show = !show }, primary = false, rect = true)
        }
        Btn("Guardar", { vm.editChip(chip.uid, label, db.clients.getOrNull(cl - 1)?.id, db.categories.getOrNull(ca - 1)?.id); close() }, Modifier.fillMaxWidth())
        Btn(if (del) "Confirmar: quitar del inventario" else "Quitar del inventario", { if (del) { vm.deleteChip(chip.uid); close() } else del = true }, Modifier.fillMaxWidth(), primary = false)
        if (del) Text("Solo se borra el registro de esta app; el chip físico no cambia.", style = T.small, color = p.muted)
    }
}
