package com.nudge.tags.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Client(val id: String, val name: String)
data class Category(val id: String, val name: String)
data class Chip(
    val uid: String, val label: String, val clientId: String?, val categoryId: String?,
    val content: String, val locked: Boolean, val protectedByPwd: Boolean,
    val pwdEnc: String?, val updatedAt: Long,
)
data class Db(val clients: List<Client>, val categories: List<Category>, val chips: List<Chip>)

fun newId() = UUID.randomUUID().toString().take(8)

/** Un único archivo JSON; alcanza para miles de chips. Es el formato que luego sincroniza con Nudge Manager. */
class Store(private val file: File) {
    private val _db = MutableStateFlow(read())
    val db: StateFlow<Db> = _db

    @Synchronized
    fun update(f: (Db) -> Db) {
        val n = f(_db.value)
        _db.value = n
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json(n).toString())
        tmp.renameTo(file)
    }

    private fun read(): Db = try {
        val o = JSONObject(file.readText())
        Db(
            o.getJSONArray("clients").list { Client(it.getString("id"), it.getString("name")) },
            o.getJSONArray("categories").list { Category(it.getString("id"), it.getString("name")) },
            o.getJSONArray("chips").list {
                Chip(
                    it.getString("uid"), it.getString("label"), it.optString("client").ifEmpty { null }, it.optString("category").ifEmpty { null },
                    it.optString("content"), it.optBoolean("locked"), it.optBoolean("protected"), it.optString("pwd").ifEmpty { null }, it.optLong("at"),
                )
            },
        )
    } catch (e: Exception) {
        Db(emptyList(), listOf(Category(newId(), "General")), emptyList())
    }

    private fun json(d: Db) = JSONObject()
        .put("clients", JSONArray(d.clients.map { JSONObject().put("id", it.id).put("name", it.name) }))
        .put("categories", JSONArray(d.categories.map { JSONObject().put("id", it.id).put("name", it.name) }))
        .put("chips", JSONArray(d.chips.map {
            JSONObject().put("uid", it.uid).put("label", it.label).put("client", it.clientId).put("category", it.categoryId)
                .put("content", it.content).put("locked", it.locked).put("protected", it.protectedByPwd)
                .put("pwd", it.pwdEnc).put("at", it.updatedAt)
        }))

    private fun <T> JSONArray.list(f: (JSONObject) -> T) = List(length()) { f(getJSONObject(it)) }
}

/** Las contraseñas de los chips se guardan cifradas con una clave del Keystore del dispositivo. */
object Vault {
    private const val ALIAS = "nudge_chip_pwd"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
        )
        return g.generateKey()
    }

    fun enc(s: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(c.iv + c.doFinal(s.toByteArray()), Base64.NO_WRAP)
    }

    fun dec(s: String): String {
        val b = Base64.decode(s, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b.copyOf(12))) }
        return String(c.doFinal(b, 12, b.size - 12))
    }
}
