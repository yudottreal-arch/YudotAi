package com.yudot.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Brain {
    private const val URL_AI = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent"

    /** Mengembalikan (jawaban, berhasil). */
    suspend fun ask(key: String, history: List<Message>, english: Boolean): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        fun part(t: String) = JSONArray().put(JSONObject().put("text", t))
        val rules = "Kamu Yudot, asisten di HP Android. Jawab singkat tanpa markdown dalam bahasa " +
            (if (english) "Inggris" else "Indonesia") +
            ". Jika pengguna jelas ingin membuka aplikasi, balas hanya: BUKA: nama aplikasi. " +
            "Kamu tidak bisa melakukan tindakan lain, jangan mengaku sudah melakukannya."
        val contents = JSONArray()
        history.takeLast(10).dropWhile { !it.fromUser }.forEach {
            contents.put(JSONObject().put("role", if (it.fromUser) "user" else "model").put("parts", part(it.text)))
        }
        val body = JSONObject().put("system_instruction", JSONObject().put("parts", part(rules))).put("contents", contents)
        try {
            val c = URL(URL_AI).openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.connectTimeout = 15000
            c.readTimeout = 30000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key)
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            if (code != 200) return@withContext when (code) {
                400, 401, 403 -> "API key ditolak (kode $code). Periksa di Pengaturan."
                429 -> "Kuota AI habis untuk sementara. Coba lagi nanti."
                else -> "Layanan AI gagal (kode $code)."
            } to false
            val parts = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                .getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
            (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }.trim() to true
        } catch (e: Exception) {
            "Tidak bisa menghubungi AI. Periksa internet Anda." to false
        }
    }
}
