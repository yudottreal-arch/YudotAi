package com.yudot.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** API key dienkripsi dengan Android Keystore; riwayat disimpan lokal. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("yudot", Context.MODE_PRIVATE)
    private fun secret(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("yudot", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("yudot", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }
    var apiKey: String
        get() = try {
            val data = Base64.decode(prefs.getString("key", "")!!, Base64.NO_WRAP)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, data, 0, 12))
            String(c.doFinal(data, 12, data.size - 12))
        } catch (e: Exception) { "" }
        set(value) {
            if (value.isBlank()) { prefs.edit().remove("key").apply(); return }
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, secret())
            val data = c.iv + c.doFinal(value.trim().toByteArray())
            prefs.edit().putString("key", Base64.encodeToString(data, Base64.NO_WRAP)).apply()
        }
    fun save(list: List<Message>) {
        val a = JSONArray()
        list.filter { !it.private }.takeLast(50).forEach { a.put(JSONObject().put("u", it.fromUser).put("t", it.text)) }
        prefs.edit().putString("history", a.toString()).apply()
    }
    fun load(): List<Message> {
        val a = JSONArray(prefs.getString("history", "[]"))
        return (0 until a.length()).map { a.getJSONObject(it).let { o -> Message(o.getBoolean("u"), o.getString("t")) } }
    }
}
