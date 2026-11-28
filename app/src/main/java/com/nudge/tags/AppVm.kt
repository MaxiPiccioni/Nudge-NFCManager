package com.nudge.tags

import android.app.Application
import android.nfc.Tag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nudge.tags.data.*
import com.nudge.tags.nfc.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class NfcState { Absent, Off, On }

/** Datos que se asignan al chip cuando la operación termina bien. */
data class Meta(val label: String = "", val clientId: String? = null, val categoryId: String? = null)

class AppVm(app: Application) : AndroidViewModel(app) {
    private val store = Store(File(app.filesDir, "nudge.json"))
    private val prefs = app.getSharedPreferences("nudge", 0)
    val db = store.db

    var theme by mutableStateOf(prefs.getString("theme", "system")!!); private set
    var managerUrl by mutableStateOf(prefs.getString("manager", "")!!); private set
    var nfcState by mutableStateOf(NfcState.On)

    // Bloqueo de la app (PIN/patrón/huella del celular) y contenido copiado para clonar.
    var lockEnabled by mutableStateOf(prefs.getBoolean("lock", false)); private set
    var locked by mutableStateOf(prefs.getBoolean("lock", false))
    var deviceSecure by mutableStateOf(true)
    var clip by mutableStateOf<ByteArray?>(null); private set
    var clipText by mutableStateOf(""); private set

    // Operación a la espera de un chip, último resultado, modo lote.
    var pending by mutableStateOf<Op?>(null); private set
    var outcome by mutableStateOf<Outcome?>(null); private set
    var busy by mutableStateOf(false); private set
    var lastRead by mutableStateOf<TagInfo?>(null); private set
    var batch by mutableStateOf(false)
    var counter by mutableIntStateOf(1)
    private var meta = Meta()
    private var lastOp: Op? = null

    fun arm(op: Op, m: Meta = Meta()) { pending = op; lastOp = op; meta = m; outcome = null }
    fun retry() { lastOp?.let { arm(it, meta) } }
    fun dismiss() { pending = null; outcome = null }

    fun onTag(tag: Tag) {
        val op = pending ?: return
        if (busy || locked) return
        busy = true
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                NfcOps.run(tag, op, counter) { uid -> db.value.chips.find { it.uid == uid }?.pwdEnc?.let { runCatching { Vault.dec(it) }.getOrNull() } }
            }
            outcome = r
            if (r is Outcome.Ok) {
                save(op, r.info)
                if (op == Op.Read) lastRead = r.info
                if (op == Op.Copy) { clip = r.raw; clipText = r.info.content }
            }
            val keepArmed = (op is Op.Write || op is Op.Paste) && batch
            if (keepArmed && r is Outcome.Ok) counter++
            if (!keepArmed) pending = null
            busy = false
        }
    }

    private fun save(op: Op, i: TagInfo) = store.update { d ->
        val old = d.chips.find { it.uid == i.uid }
        val chip = Chip(
            uid = i.uid,
            label = meta.label.replace("{n}", counter.toString()).ifBlank { old?.label ?: i.type },
            clientId = meta.clientId ?: old?.clientId,
            categoryId = meta.categoryId ?: old?.categoryId,
            content = i.content, locked = i.locked, protectedByPwd = i.protectedByPwd,
            pwdEnc = when (op) {
                is Op.SetPassword -> Vault.enc(op.password)
                is Op.RemovePassword, is Op.Reset -> null
                else -> old?.pwdEnc?.takeIf { i.protectedByPwd }
            },
            updatedAt = System.currentTimeMillis(),
        )
        d.copy(chips = d.chips.filterNot { it.uid == i.uid } + chip)
    }

    fun applyTheme(v: String) { theme = v; prefs.edit().putString("theme", v).apply() }
    fun setLock(v: Boolean) { lockEnabled = v; prefs.edit().putBoolean("lock", v).apply() }
    fun setManager(v: String) { managerUrl = v; prefs.edit().putString("manager", v).apply() }

    fun editChip(uid: String, label: String, clientId: String?, categoryId: String?) = store.update { d ->
        d.copy(chips = d.chips.map { if (it.uid == uid) it.copy(label = label.trim().ifBlank { it.label }, clientId = clientId, categoryId = categoryId) else it })
    }
    fun deleteChip(uid: String) = store.update { d -> d.copy(chips = d.chips.filterNot { it.uid == uid }) }
    fun savedPassword(c: Chip): String? = c.pwdEnc?.let { runCatching { Vault.dec(it) }.getOrNull() }

    fun saveClient(id: String?, name: String) = store.update { d ->
        val n = name.trim()
        if (n.isEmpty()) d
        else if (id == null) d.copy(clients = d.clients + Client(newId(), n))
        else d.copy(clients = d.clients.map { if (it.id == id) it.copy(name = n) else it })
    }
    fun deleteClient(id: String) = store.update { d ->
        d.copy(clients = d.clients.filterNot { it.id == id }, chips = d.chips.map { if (it.clientId == id) it.copy(clientId = null) else it })
    }
    fun saveCategory(id: String?, name: String) = store.update { d ->
        val n = name.trim()
        if (n.isEmpty()) d
        else if (id == null) d.copy(categories = d.categories + Category(newId(), n))
        else d.copy(categories = d.categories.map { if (it.id == id) it.copy(name = n) else it })
    }
    fun deleteCategory(id: String) = store.update { d ->
        d.copy(categories = d.categories.filterNot { it.id == id }, chips = d.chips.map { if (it.categoryId == id) it.copy(categoryId = null) else it })
    }

    fun exportCsv(): String {
        val d = db.value
        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val rows = d.chips.map { c ->
            listOf(
                c.uid, c.label, d.clients.find { it.id == c.clientId }?.name ?: "", d.categories.find { it.id == c.categoryId }?.name ?: "",
                c.content, if (c.protectedByPwd) "si" else "no", if (c.locked) "si" else "no", c.updatedAt.toString(),
            ).joinToString(",") { q(it) }
        }
        return (listOf("uid,nombre,cliente,categoria,contenido,con_contrasena,bloqueado,actualizado") + rows).joinToString("\n")
    }
}
