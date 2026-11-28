package com.nudge.tags.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nudge.tags.AppVm
import com.nudge.tags.NfcState
import com.nudge.tags.nfc.Op
import com.nudge.tags.ui.components.*
import com.nudge.tags.ui.theme.LocalPal
import com.nudge.tags.ui.theme.T

@Composable
fun SecurityScreen(vm: AppVm, tab: Int, onTab: (Int) -> Unit, back: () -> Unit) {
    val p = LocalPal.current
    val on = vm.nfcState == NfcState.On
    var pass by rememberSaveable { mutableStateOf("") }
    var current by rememberSaveable { mutableStateOf("") }
    var readToo by rememberSaveable { mutableStateOf(false) }
    var word by rememberSaveable { mutableStateOf("") }
    var confirmErase by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    Screen("Seguridad", "Protegé, bloqueá o vaciá un chip.", back) {
        Choices(listOf("Contraseña", "Bloqueo", "Borrar", "Resetear"), tab, onTab)
        when (tab) {
            0 -> {
                Panel {
                    SectionTitle("Poner contraseña")
                    Text("Nadie puede modificar el chip sin la clave, pero se sigue leyendo normal: el enlace abre igual. Solo NTAG213, 215 y 216.", style = T.small, color = p.muted)
                    Field("Contraseña (mínimo 4 caracteres)", pass, { pass = it }, secret = true)
                    Toggle("Proteger también la lectura", if (readToo) "Los celulares no podrán abrir el enlace sin la clave." else null, readToo) { readToo = it }
                    Btn("Poner contraseña", { vm.arm(Op.SetPassword(pass, readToo)); pass = "" }, Modifier.fillMaxWidth(), enabled = pass.length >= 4 && on, icon = Icons.Default.Lock)
                }
                Panel {
                    SectionTitle("Quitar contraseña")
                    Text("Si el chip ya está en tu inventario se usa la clave guardada. Si no, escribila acá.", style = T.small, color = p.muted)
                    Field("Contraseña actual (opcional)", current, { current = it }, secret = true)
                    Btn("Quitar contraseña", { vm.arm(Op.RemovePassword(current.ifBlank { null })); current = "" }, Modifier.fillMaxWidth(), primary = false, enabled = on)
                }
            }
            1 -> Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Ico(Icons.Default.Warning, null, p.text)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionTitle("Bloqueo permanente")
                        Text("Es irreversible. El chip queda en solo lectura para siempre: no se puede reescribir, borrar ni quitar la contraseña. Usalo solo en chips que ya están terminados.", style = T.small, color = p.muted)
                    }
                }
                Field("Escribí BLOQUEAR para confirmar", word, { word = it })
                Btn("Bloquear para siempre", { vm.arm(Op.Lock); word = "" }, Modifier.fillMaxWidth(), enabled = word.trim().uppercase() == "BLOQUEAR" && on)
            }
            2 -> Panel {
                SectionTitle("Borrar contenido")
                Text("Deja el chip vacío y listo para grabar de nuevo. Si tiene contraseña se usa la guardada. No funciona en chips bloqueados.", style = T.small, color = p.muted)
                Btn("Borrar contenido", { confirmErase = true }, Modifier.fillMaxWidth(), primary = false, enabled = on)
            }
            else -> Panel {
                SectionTitle("Resetear chip")
                Text("Lo deja como de fábrica: quita la contraseña, borra el contenido y apaga los datos en vivo. El contador de toques conserva su cuenta y un bloqueo permanente no se puede deshacer.", style = T.small, color = p.muted)
                Field("Contraseña actual (opcional)", current, { current = it }, secret = true)
                Btn("Resetear chip", { confirmReset = true }, Modifier.fillMaxWidth(), primary = false, enabled = on)
            }
        }
    }
    if (confirmReset) Confirm("¿Resetear el chip?", "Se quita la contraseña, se borra el contenido y se apagan los datos en vivo. Después acercá el chip para confirmar.", "Sí, resetear", { vm.arm(Op.Reset(current.ifBlank { null })); current = "" }, { confirmReset = false })
    if (confirmErase) Confirm("¿Borrar el chip?", "Se elimina lo que tenga grabado. Después acercá el chip para confirmar.", "Sí, borrar", { vm.arm(Op.Erase) }, { confirmErase = false })
}
