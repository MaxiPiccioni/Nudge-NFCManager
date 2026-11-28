package com.nudge.tags.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.Meta
import com.nudge.tags.NfcState
import com.nudge.tags.nfc.Kind
import com.nudge.tags.nfc.Mirror
import com.nudge.tags.nfc.Op
import com.nudge.tags.nfc.Payload
import com.nudge.tags.ui.components.*
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T
import com.nudge.tags.ui.theme.ms

@Composable
fun ReadScreen(vm: AppVm, back: () -> Unit) {
    Screen("Leer chip", "Apoyá un chip para ver su UID, tipo, memoria y contenido. Cada lectura queda guardada en el inventario.", back) {
        Btn("Escanear chip", { vm.arm(Op.Read) }, Modifier.fillMaxWidth(), enabled = vm.nfcState == NfcState.On, icon = Icons.Default.Search)
        Crossfade(vm.lastRead, animationSpec = tween(ms(250)), label = "lastRead") { last ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (last == null) Empty(text = "Todavía no leíste ningún chip en esta sesión.")
                else { SectionTitle("Última lectura"); TagCard(last) }
            }
        }
    }
}

@Composable
fun WriteScreen(vm: AppVm, back: () -> Unit) {
    val p = LocalPal.current
    val db by vm.db.collectAsState()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var tpl by rememberSaveable { mutableIntStateOf(0) }
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var v1 by rememberSaveable { mutableStateOf("") }
    var v2 by rememberSaveable { mutableStateOf("") }
    var v3 by rememberSaveable { mutableStateOf("") }
    var mir by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("") }
    var cl by rememberSaveable { mutableIntStateOf(0) }
    var ca by rememberSaveable { mutableIntStateOf(0) }
    val on = vm.nfcState == NfcState.On
    val k = Kind.entries[kind]
    val mirror = if (k == Kind.URL) Mirror.entries[mir] else Mirror.NONE
    val clientOpts = listOf("Sin cliente") + db.clients.map { it.name }
    val catOpts = listOf("Sin categoría") + db.categories.map { it.name }
    val ci = cl.coerceIn(0, clientOpts.lastIndex)
    val ai = ca.coerceIn(0, catOpts.lastIndex)
    val meta = Meta(label.trim(), db.clients.getOrNull(ci - 1)?.id, db.categories.getOrNull(ai - 1)?.id)

    Screen("Grabar chip", "Creá contenido nuevo o clonalo desde otro chip. Después de grabar se verifica.", back) {
        Choices(listOf("Crear", "Clonar"), mode, { mode = it })
        if (mode == 0) {
            SectionTitle("Plantilla por vertical")
            Choices(
                listOf("Ninguna") + Templates.map { it.name }, tpl,
                { i ->
                    tpl = i
                    if (i > 0) {
                        val t = Templates[i - 1]
                        val base = vm.managerUrl.trim().trimEnd('/').ifBlank { "https://tu-dominio.com" }
                        kind = t.kind.ordinal; v1 = t.v1.replace("{base}", base); v2 = t.v2; v3 = ""
                        mir = t.mirror.ordinal; label = t.label
                        val ix = db.categories.indexOfFirst { it.name == t.category }
                        if (ix >= 0) ca = ix + 1 else { vm.saveCategory(null, t.category); ca = db.categories.size + 1 }
                    }
                },
            )
            if (tpl > 0) {
                Text(Templates[tpl - 1].desc, style = T.small, color = p.muted)
                if (vm.managerUrl.isBlank()) Text("Cargá tu URL base en Ajustes para que el enlace salga con tu dominio.", style = T.small, color = p.faint)
            }
            Choices(Kind.entries.map { it.label }, kind, { kind = it; tpl = 0; v1 = ""; v2 = ""; v3 = ""; mir = 0 })
            Panel {
                when (k) {
                    Kind.URL -> {
                        Field("Enlace", v1, { v1 = it }, placeholder = "tu-dominio.com/c/{n}…", keyboard = KeyboardType.Uri)
                        Text("Usá {n} para numerar y {uid} para el UID: un enlace único por chip.", style = T.small, color = p.muted)
                        Text("Datos en vivo", style = T.cap, color = p.muted)
                        Choices(Mirror.entries.map { it.label }, mir, { mir = it })
                        if (mirror != Mirror.NONE) Text(
                            "El chip escribe solo " + when (mirror) {
                                Mirror.UID -> "su UID"
                                Mirror.COUNTER -> "un contador de toques"
                                else -> "su UID y un contador de toques"
                            } + " en el parámetro t= del enlace cada vez que se lee. Tu servidor lo usa para contar visitas o detectar copias. Solo NTAG213, 215 y 216; el contador también suma las lecturas de esta app.",
                            style = T.small, color = p.muted,
                        )
                    }
                    Kind.TEXT -> Field("Texto", v1, { v1 = it }, placeholder = "Escribí el mensaje…", multiline = true)
                    Kind.WHATSAPP -> {
                        Field("Número con código de país", v1, { v1 = it }, placeholder = "5491122334455…", keyboard = KeyboardType.Phone)
                        Field("Mensaje (opcional)", v2, { v2 = it }, placeholder = "Hola, quiero consultar…")
                    }
                    Kind.PHONE -> Field("Teléfono", v1, { v1 = it }, placeholder = "+54 11 2233 4455…", keyboard = KeyboardType.Phone)
                    Kind.EMAIL -> {
                        Field("Email", v1, { v1 = it }, placeholder = "hola@tuempresa.com…", keyboard = KeyboardType.Email)
                        Field("Asunto (opcional)", v2, { v2 = it }, placeholder = "Consulta…")
                    }
                    Kind.VCARD -> {
                        Field("Nombre", v1, { v1 = it }, placeholder = "Nombre y apellido…")
                        Field("Teléfono", v2, { v2 = it }, placeholder = "+54 11 2233 4455…", keyboard = KeyboardType.Phone)
                        Field("Email", v3, { v3 = it }, placeholder = "hola@tuempresa.com…", keyboard = KeyboardType.Email)
                    }
                }
            }
        } else {
            Panel {
                SectionTitle("Clonar un chip")
                Text("Copiá el contenido de un chip y pegalo en uno o varios chips nuevos. No copia contraseña, bloqueo ni datos en vivo.", style = T.small, color = p.muted)
                Btn("1 · Copiar de un chip", { vm.arm(Op.Copy) }, Modifier.fillMaxWidth(), primary = vm.clip == null, enabled = on)
                if (vm.clip == null) Text("Todavía no copiaste ningún chip.", style = T.small, color = p.faint)
                else KeyVal("Copiado", vm.clipText.ifBlank { "Contenido sin texto" })
            }
        }
        SectionTitle("Organizar")
        Panel {
            Field("Nombre del chip (opcional)", label, { label = it }, placeholder = "Ej.: Mostrador {n}…")
            Text("Cliente", style = T.cap, color = p.muted)
            Choices(clientOpts, ci, { cl = it })
            Text("Categoría", style = T.cap, color = p.muted)
            Choices(catOpts, ai, { ca = it })
            if (db.clients.isEmpty()) Text("Creá clientes en la pestaña Clientes.", style = T.small, color = p.faint)
        }
        Panel {
            Toggle("Modo lote", "Graba o pega varios chips seguidos y suma {n} solo.", vm.batch) { vm.batch = it }
            if (vm.batch) Field("Empezar en", vm.counter.toString(), { vm.counter = it.toIntOrNull()?.coerceAtLeast(0) ?: 0 }, keyboard = KeyboardType.Number)
        }
        if (mode == 0) {
            Btn(
                "Grabar chip",
                { vm.arm(Op.Write(Payload(k, v1.trim(), v2.trim(), v3.trim()), mirror), meta) },
                Modifier.fillMaxWidth(), enabled = v1.isNotBlank() && on, icon = Icons.Default.Edit,
            )
        } else {
            Btn("2 · Pegar en chip", { vm.clip?.let { vm.arm(Op.Paste(it), meta) } }, Modifier.fillMaxWidth(), enabled = vm.clip != null && on, icon = Icons.Default.Edit)
        }
    }
}
