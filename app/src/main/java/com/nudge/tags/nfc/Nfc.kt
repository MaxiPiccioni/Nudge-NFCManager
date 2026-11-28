package com.nudge.tags.nfc

import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.TagLostException
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.io.IOException
import java.security.MessageDigest

enum class Kind(val label: String) {
    URL("Enlace"), TEXT("Texto"), WHATSAPP("WhatsApp"), PHONE("Teléfono"), EMAIL("Email"), VCARD("Contacto")
}

/** v1..v3 dependen del tipo: URL(v1=enlace), WHATSAPP(v1=número, v2=mensaje), VCARD(v1=nombre, v2=tel, v3=email)… */
data class Payload(val kind: Kind, val v1: String, val v2: String = "", val v3: String = "")

/**
 * "Datos en vivo" de NTAG21x: el chip escribe solo, en cada lectura, su UID (14 hex) y/o un contador de toques
 * (6 dígitos) dentro del enlace, en la posición marcada con X. El servidor los lee del parámetro t=.
 */
enum class Mirror(val label: String, val conf: Int, val len: Int, val counter: Boolean) {
    NONE("Ninguno", 0, 0, false),
    UID("UID", 1, 14, false),
    COUNTER("Contador", 2, 6, true),
    BOTH("UID + contador", 3, 21, true);

    val placeholder: String
        get() = when (this) {
            NONE -> ""
            UID -> "X".repeat(14)
            COUNTER -> "X".repeat(6)
            BOTH -> "X".repeat(14) + "x" + "X".repeat(6)
        }
}

sealed interface Op {
    data object Read : Op
    data class Write(val payload: Payload, val mirror: Mirror = Mirror.NONE) : Op
    data class SetPassword(val password: String, val protectRead: Boolean) : Op
    data class RemovePassword(val password: String?) : Op
    data object Lock : Op
    data object Erase : Op
    /** Deja el chip como de fábrica (menos contador y bloqueo permanente, que no se pueden deshacer). */
    data class Reset(val password: String?) : Op
    data object Copy : Op
    class Paste(val raw: ByteArray) : Op
}

data class TagInfo(
    val uid: String, val type: String, val capacity: Int, val used: Int,
    val content: String, val protectedByPwd: Boolean, val locked: Boolean,
    val mirror: Mirror = Mirror.NONE, val touches: Int? = null,
)

sealed interface Outcome {
    data class Ok(val info: TagInfo, val msg: String, val raw: ByteArray? = null) : Outcome
    data class Fail(val msg: String) : Outcome
}

/** {uid} y {n} se reemplazan al grabar: un enlace único por chip. {mirror} marca dónde van los datos en vivo. */
fun Payload.record(uid: String, n: Int, mirror: Mirror = Mirror.NONE): NdefRecord {
    fun t(s: String) = s.replace("{uid}", uid.replace(":", "")).replace("{n}", n.toString())
    return when (kind) {
        Kind.URL -> {
            var u = t(v1).trim()
            if (mirror != Mirror.NONE) u = if ("{mirror}" in u) u.replace("{mirror}", mirror.placeholder) else u + (if ('?' in u) "&t=" else "?t=") + mirror.placeholder
            NdefRecord.createUri(if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(u)) u else "https://$u")
        }
        Kind.TEXT -> NdefRecord.createTextRecord("es", t(v1))
        Kind.WHATSAPP -> NdefRecord.createUri("https://wa.me/${v1.filter(Char::isDigit)}" + if (v2.isBlank()) "" else "?text=" + Uri.encode(t(v2)))
        Kind.PHONE -> NdefRecord.createUri("tel:" + v1.filter { it.isDigit() || it == '+' })
        Kind.EMAIL -> NdefRecord.createUri("mailto:" + v1.trim() + if (v2.isBlank()) "" else "?subject=" + Uri.encode(t(v2)))
        Kind.VCARD -> NdefRecord.createMime("text/vcard", "BEGIN:VCARD\nVERSION:3.0\nFN:$v1\nTEL:$v2\nEMAIL:$v3\nEND:VCARD".toByteArray())
    }
}

fun describe(msg: NdefMessage?): String {
    val r = msg?.records?.firstOrNull() ?: return ""
    return when {
        r.tnf == NdefRecord.TNF_EMPTY -> ""
        r.tnf == NdefRecord.TNF_WELL_KNOWN && r.type.contentEquals(NdefRecord.RTD_TEXT) && r.payload.isNotEmpty() -> {
            val l = r.payload[0].toInt() and 0x3F
            String(r.payload, 1 + l, r.payload.size - 1 - l, Charsets.UTF_8)
        }
        r.tnf == NdefRecord.TNF_MIME_MEDIA && String(r.type) == "text/vcard" -> "Contacto (vCard)"
        else -> r.toUri()?.toString() ?: "${r.payload.size} bytes"
    }
}

private fun indexOfSub(b: ByteArray, sub: ByteArray): Int {
    outer@ for (i in 0..b.size - sub.size) {
        for (j in sub.indices) if (b[i + j] != sub[j]) continue@outer
        return i
    }
    return -1
}

object NfcOps {
    fun hex(b: ByteArray) = b.joinToString(":") { "%02X".format(it) }

    /** NTAG21x tiene PWD de 32 bits + PACK de 16: se derivan de la clave escrita. */
    fun key(p: String): Pair<ByteArray, ByteArray> {
        val h = MessageDigest.getInstance("SHA-256").digest("nudge:$p".toByteArray())
        return h.copyOf(4) to h.copyOfRange(4, 6)
    }

    /** Se llama fuera del hilo principal. [saved] devuelve la contraseña guardada para un UID. */
    fun run(tag: Tag, op: Op, n: Int, saved: (String) -> String?): Outcome = try {
        exec(tag, op, n, saved)
    } catch (e: TagLostException) {
        Outcome.Fail("Se perdió el contacto con el chip. Mantené el celular quieto sobre él y reintentá.")
    } catch (e: IOException) {
        Outcome.Fail("No pude comunicarme con el chip. Reintentá acercándolo mejor.")
    } catch (e: Exception) {
        Outcome.Fail(e.message ?: "Error inesperado.")
    }

    private fun exec(tag: Tag, op: Op, n: Int, saved: (String) -> String?): Outcome {
        val uid = hex(tag.id)
        val m = MifareUltralight.get(tag)
        val nt = m?.let { it.connect(); ntag(it) }
        if (nt == null) {
            runCatching { m?.close() }
            return viaNdef(tag, op, uid, n)
        }
        try {
            return viaNtag(nt, tag, op, uid, n, saved(uid))
        } finally {
            runCatching { nt.m.close() }
        }
    }

    private fun ntag(m: MifareUltralight): Ntag? {
        val v = try { m.transceive(byteArrayOf(0x60)) } catch (e: IOException) { return null }
        // shortcut: solo NTAG213/215/216; Ultralight EV1 y otros caen al camino NDEF sin contraseña ni datos en vivo.
        return when (v.getOrNull(6)?.toInt()) {
            0x0F -> Ntag(m, "NTAG213", 144, 0x29)
            0x11 -> Ntag(m, "NTAG215", 504, 0x83)
            0x13 -> Ntag(m, "NTAG216", 888, 0xE3)
            else -> null
        }
    }

    private fun done(op: Op) = when (op) {
        Op.Read -> "Chip leído"
        is Op.Write -> "Chip grabado y verificado"
        Op.Erase -> "Contenido borrado"
        is Op.Reset -> "Chip reseteado"
        is Op.SetPassword -> "Contraseña puesta y comprobada"
        is Op.RemovePassword -> "Contraseña quitada"
        Op.Lock -> "Chip bloqueado para siempre"
        Op.Copy -> "Contenido copiado"
        is Op.Paste -> "Contenido pegado y verificado"
    }

    private fun viaNtag(t: Ntag, tag: Tag, op: Op, uid: String, n: Int, saved: String?): Outcome {
        fun unlock() {
            if (t.prot) t.auth(saved ?: error("Este chip tiene contraseña y no la tengo guardada. Usá Seguridad → Quitar contraseña e ingresala."))
        }
        var raw: ByteArray? = null
        when (op) {
            Op.Read -> if (t.rdProt) unlock()
            Op.Copy -> {
                if (t.rdProt) unlock()
                raw = (t.read() ?: error("El chip está vacío: no hay nada para copiar.")).toByteArray()
            }
            is Op.Write -> {
                check(op.mirror == Mirror.NONE || op.payload.kind == Kind.URL) { "Los datos en vivo solo se pueden agregar a un enlace." }
                unlock()
                val msg = NdefMessage(op.payload.record(uid, n, op.mirror))
                val b = msg.toByteArray()
                val at = if (op.mirror == Mirror.NONE) 0 else indexOfSub(b, op.mirror.placeholder.toByteArray()).also { check(it >= 0) { "No encontré dónde poner los datos en vivo en el enlace." } }
                t.write(msg)
                t.setMirror(op.mirror, (if (b.size < 255) 2 else 4) + at)
                t.verify(msg, at, op.mirror.len)
            }
            is Op.Paste -> {
                unlock()
                val msg = NdefMessage(op.raw)
                t.write(msg)
                t.setMirror(Mirror.NONE, 0)
                t.verify(msg, 0, 0)
            }
            Op.Erase -> { unlock(); t.write(null); t.setMirror(Mirror.NONE, 0) }
            is Op.Reset -> {
                check(!t.locked()) { "Este chip está bloqueado para siempre: no se puede resetear." }
                if (t.prot) {
                    t.auth(op.password ?: saved ?: error("Este chip tiene contraseña. Ingresala para resetearlo."))
                    t.clearPassword()
                }
                t.write(null)
                t.factoryConfig()
            }
            is Op.SetPassword -> {
                check(!t.prot) { "Este chip ya tiene contraseña. Quitala primero." }
                t.setPassword(op.password, op.protectRead)
                t.checkEnforced(op.protectRead) // prueba, sin clave, que el chip realmente rechaza escrituras ajenas
                t.auth(op.password)
            }
            is Op.RemovePassword -> {
                check(t.prot) { "Este chip no tiene contraseña." }
                t.auth(op.password ?: saved ?: error("Ingresá la contraseña actual del chip."))
                t.clearPassword()
            }
            Op.Lock -> {
                unlock()
                val info = t.info(uid)
                t.m.close() // Ndef no puede conectarse con MifareUltralight abierto
                lockNdef(tag)
                return Outcome.Ok(info.copy(locked = true), done(op))
            }
        }
        return Outcome.Ok(t.info(uid), done(op), raw)
    }

    private fun lockNdef(tag: Tag) {
        val nd = Ndef.get(tag) ?: error("Este chip no se puede bloquear.")
        nd.connect()
        try { check(nd.makeReadOnly()) { "No se pudo bloquear el chip." } } finally { nd.close() }
    }

    private fun viaNdef(tag: Tag, op: Op, uid: String, n: Int): Outcome {
        if (op is Op.SetPassword || op is Op.RemovePassword) return Outcome.Fail("Este chip no admite contraseña. Funciona con NTAG213, NTAG215 y NTAG216.")
        if (op is Op.Write && op.mirror != Mirror.NONE) return Outcome.Fail("Los datos en vivo (UID y contador) solo funcionan con NTAG213, NTAG215 y NTAG216.")
        val type = tag.techList.firstOrNull { "Mifare" in it }?.substringAfterLast('.') ?: "NFC"
        val toWrite: NdefMessage? = when (op) {
            is Op.Write -> NdefMessage(op.payload.record(uid, n))
            is Op.Paste -> NdefMessage(op.raw)
            else -> null
        }
        val ndef = Ndef.get(tag)
        if (ndef == null) {
            val f = NdefFormatable.get(tag) ?: return Outcome.Fail("Este chip no es compatible con NDEF.")
            if (toWrite == null) return Outcome.Fail("El chip está vacío (sin formato NDEF). Grabalo primero.")
            f.connect()
            try { f.format(toWrite) } finally { f.close() }
            return Outcome.Ok(TagInfo(uid, type, 0, 0, "", false, false), "Chip formateado y grabado")
        }
        ndef.connect()
        try {
            when {
                toWrite != null -> {
                    check(ndef.isWritable) { "El chip está bloqueado (solo lectura)." }
                    check(toWrite.toByteArray().size <= ndef.maxSize) { "No entra: el chip tiene ${ndef.maxSize} bytes." }
                    ndef.writeNdefMessage(toWrite)
                }
                op == Op.Erase || op is Op.Reset -> {
                    check(ndef.isWritable) { "El chip está bloqueado (solo lectura)." }
                    ndef.writeNdefMessage(NdefMessage(NdefRecord(NdefRecord.TNF_EMPTY, null, null, null)))
                }
                op == Op.Lock -> check(ndef.makeReadOnly()) { "Este chip no se puede bloquear." }
            }
            val msg = ndef.ndefMessage
            val raw = if (op == Op.Copy) (msg ?: error("El chip está vacío: no hay nada para copiar.")).toByteArray() else null
            return Outcome.Ok(
                TagInfo(uid, type, ndef.maxSize, msg?.toByteArray()?.size ?: 0, describe(msg), false, !ndef.isWritable),
                done(op), raw,
            )
        } finally {
            runCatching { ndef.close() }
        }
    }
}

/** NTAG213/215/216 vía comandos de página: permite leer/escribir con la contraseña ya autenticada. */
private class Ntag(val m: MifareUltralight, val name: String, val cap: Int, val cfg: Int) {
    /** prot: hay contraseña de escritura. rdProt: también protege la lectura (ahí ni la config se puede leer sin clave). */
    var prot = false; private set
    var rdProt = false; private set

    init {
        try {
            val c = m.readPages(cfg)
            prot = (c[3].toInt() and 0xFF) < 0xFF
            rdProt = prot && (c[4].toInt() and 0x80) != 0
        } catch (e: IOException) {
            // El chip rechaza leer la config sin clave => protegido contra lectura. Tras el NAK hay que reactivarlo.
            m.close(); m.connect()
            prot = true; rdProt = true
        }
    }

    fun locked() = (m.readPages(0)[15].toInt() and 0xFF) == 0x0F

    /** Reactiva el chip: descarta cualquier autenticación previa, como si lo apoyara otra app. */
    private fun reactivate() { m.close(); m.connect() }

    /**
     * Comprueba que la protección funciona: sin autenticar, el chip tiene que rechazar escribir (o leer, si se protegió la lectura).
     * Si acepta, es un chip que ignora la contraseña (copias no originales) y no sirve para proteger.
     */
    fun checkEnforced(protectRead: Boolean) {
        reactivate()
        val notEnforced = "Este chip no hace respetar la contraseña: acepta escrituras sin ella. Suele pasar con copias no originales de NTAG. Usá chips NTAG213/215/216 originales."
        if (protectRead) {
            check(try { m.readPages(4); false } catch (e: IOException) { true }) { notEnforced }
        } else {
            check((m.readPages(cfg)[3].toInt() and 0xFF) == 0x04) { "El chip no guardó la protección. Reintentá acercándolo mejor." }
            val same = m.readPages(4).copyOfRange(0, 4) // se reescribe lo mismo: inofensivo si el chip no la respeta
            check(try { m.writePage(4, same); false } catch (e: IOException) { true }) { notEnforced }
        }
        reactivate() // tras un rechazo el chip queda inestable hasta reactivarlo
    }

    fun auth(p: String) {
        try { m.transceive(byteArrayOf(0x1B) + NfcOps.key(p).first) } catch (e: IOException) { throw IllegalStateException("Contraseña incorrecta.") }
    }

    fun read(): NdefMessage? {
        var d = m.readPages(4)
        if (d[0].toInt() != 3) return null
        val long = (d[1].toInt() and 0xFF) == 0xFF
        val hdr = if (long) 4 else 2
        val len = if (long) ((d[2].toInt() and 0xFF) shl 8) or (d[3].toInt() and 0xFF) else d[1].toInt() and 0xFF
        if (len == 0 || hdr + len > cap) return null
        var pg = 8
        while (d.size < hdr + len) { d += m.readPages(pg); pg += 4 }
        return NdefMessage(d.copyOfRange(hdr, hdr + len))
    }

    fun write(msg: NdefMessage?) {
        val b = msg?.toByteArray() ?: ByteArray(0)
        val head = if (b.size < 255) byteArrayOf(3, b.size.toByte()) else byteArrayOf(3, 0xFF.toByte(), (b.size shr 8).toByte(), b.size.toByte())
        var d = head + b + byteArrayOf(0xFE.toByte())
        check(d.size <= cap) { "No entra: necesita ${d.size} bytes y el chip tiene $cap." }
        d = d.copyOf((d.size + 3) / 4 * 4)
        for (i in d.indices step 4) m.writePage(4 + i / 4, d.copyOfRange(i, i + 4))
    }

    /** Relee y compara. La zona espejada [skipFrom, skipFrom+skipLen) cambia en cada lectura, así que se ignora. */
    fun verify(msg: NdefMessage, skipFrom: Int, skipLen: Int) {
        val want = msg.toByteArray()
        val got = read()?.toByteArray()
        check(got != null && got.size == want.size && want.indices.all { it in skipFrom until skipFrom + skipLen || want[it] == got[it] }) {
            "La verificación falló: el contenido grabado no coincide."
        }
    }

    /** Configura el espejo ASCII (UID/contador). off = posición en bytes desde la página 4. */
    fun setMirror(mode: Mirror, off: Int) {
        val c = m.readPages(cfg)
        val p0 = c.copyOfRange(0, 4)
        val acc = c.copyOfRange(4, 8)
        if (mode == Mirror.NONE) {
            p0[0] = (p0[0].toInt() and 0x0F).toByte()
        } else {
            check(off + mode.len <= cap) { "El enlace es demasiado largo para incluir datos en vivo." }
            p0[0] = ((p0[0].toInt() and 0x0F) or (mode.conf shl 6) or ((off % 4) shl 4)).toByte()
            p0[2] = (4 + off / 4).toByte()
        }
        if (mode.counter) acc[0] = (acc[0].toInt() or 0x10).toByte() // NFC_CNT_EN; nunca se apaga, el contador solo sube
        if (!acc.contentEquals(c.copyOfRange(4, 8))) m.writePage(cfg + 1, acc)
        if (!p0.contentEquals(c.copyOfRange(0, 4))) m.writePage(cfg, p0)
    }

    /** Vuelve la configuración a valores de fábrica: sin espejo, sin contador activo y clave FFFFFFFF. */
    fun factoryConfig() {
        val c = m.readPages(cfg)
        val p0 = c.copyOfRange(0, 4).also { it[0] = (it[0].toInt() and 0x0F).toByte(); it[2] = 0 }
        val acc = c.copyOfRange(4, 8).also { it[0] = (it[0].toInt() and 0xEF).toByte() }
        m.writePage(cfg + 2, byteArrayOf(-1, -1, -1, -1))
        m.writePage(cfg + 3, c.copyOfRange(12, 16).also { it[0] = 0; it[1] = 0 })
        if (!acc.contentEquals(c.copyOfRange(4, 8))) m.writePage(cfg + 1, acc)
        if (!p0.contentEquals(c.copyOfRange(0, 4))) m.writePage(cfg, p0)
    }

    // Orden importante: clave y acceso primero, AUTH0 al final (activa la protección).
    fun setPassword(p: String, protectRead: Boolean) {
        val (pw, pack) = NfcOps.key(p)
        val c = m.readPages(cfg)
        m.writePage(cfg + 2, pw)
        m.writePage(cfg + 3, byteArrayOf(pack[0], pack[1], 0, 0))
        m.writePage(cfg + 1, c.copyOfRange(4, 8).also { it[0] = ((it[0].toInt() and 0x7F) or (if (protectRead) 0x80 else 0)).toByte() })
        m.writePage(cfg, c.copyOfRange(0, 4).also { it[3] = 0x04 })
    }

    fun clearPassword() {
        val c = m.readPages(cfg)
        m.writePage(cfg + 1, c.copyOfRange(4, 8).also { it[0] = (it[0].toInt() and 0x7F).toByte() })
        m.writePage(cfg, c.copyOfRange(0, 4).also { it[3] = 0xFF.toByte() })
    }

    fun info(uid: String): TagInfo {
        val msg = read()
        val c = m.readPages(cfg)
        val mirror = Mirror.entries.first { it.conf == ((c[0].toInt() and 0xFF) shr 6) }
        // READ_CNT (0x39) solo responde si el contador está activado; el contador cuenta también las lecturas de esta app.
        val touches = if ((c[4].toInt() and 0x10) != 0) runCatching {
            m.transceive(byteArrayOf(0x39, 0x02)).let { (it[0].toInt() and 0xFF) or ((it[1].toInt() and 0xFF) shl 8) or ((it[2].toInt() and 0xFF) shl 16) }
        }.getOrNull() else null
        return TagInfo(uid, name, cap, msg?.toByteArray()?.size ?: 0, describe(msg), (c[3].toInt() and 0xFF) < 0xFF, locked(), mirror, touches)
    }
}
