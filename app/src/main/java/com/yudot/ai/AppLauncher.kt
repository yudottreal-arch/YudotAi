package com.yudot.ai

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings

/** Mengembalikan (balasan, berhasil), atau null jika bukan perintah aplikasi. */
object AppLauncher {
    fun handle(context: Context, input: String, english: Boolean): Pair<String, Boolean>? {
        val text = input.lowercase().trim().trimEnd('.', '!', '?').removePrefix("yudot").trimStart(',', ' ')
        val open = Regex("^(?:tolong )?(?:buka|bukakan|open|launch) (?:aplikasi |app )?(.+)$").find(text)
        val check = Regex("^(?:cek|apakah|is) (?:aplikasi )?(.+?) (?:terpasang|terinstal|installed)$").find(text)
        val list = text == "daftar aplikasi" || text == "list apps"
        if (open == null && check == null && !list) return null

        val pm = context.packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .sortedBy { it.first.lowercase() }
        fun say(id: String, en: String, ok: Boolean) = (if (english) en else id) to ok
        if (list) {
            val names = apps.joinToString("\n") { it.first }
            return say("${apps.size} aplikasi:\n$names", "${apps.size} apps:\n$names", true)
        }

        val name = (open ?: check)!!.groupValues[1].trim()
        fun clean(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        val key = clean(name)
        if (key.isEmpty()) return say("Sebutkan nama aplikasinya.", "Tell me the app name.", false)
        val exact = apps.filter { clean(it.first) == key }
        var found = exact.ifEmpty { apps.filter { clean(it.first).contains(key) } }
        if (found.isEmpty() && key.length >= 4) {
            val close = apps.map { it to Commands.distance(clean(it.first), key) }.filter { it.second <= maxOf(1, key.length / 4) }
            val best = close.minOfOrNull { it.second }
            found = close.filter { it.second == best }.map { it.first }
        }

        val system = if (open == null) null else when (name) {
            "pengaturan", "setelan", "settings" -> Intent(Settings.ACTION_SETTINGS)
            "kamera", "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            else -> null
        }
        if (system == null) {
            if (found.isEmpty()) return say("Aplikasi \"$name\" tidak ditemukan.", "I couldn't find \"$name\".", false)
            if (check != null) return say("${found.first().first} terpasang.", "${found.first().first} is installed.", true)
            if (found.size > 1) {
                val choices = found.take(5).joinToString { it.first }
                return say("Ada beberapa: $choices. Sebutkan nama lengkapnya.", "Several matches: $choices. Say the full name.", false)
            }
        }
        val label = if (system != null) name else found.first().first
        return try {
            val intent = system ?: pm.getLaunchIntentForPackage(found.first().second)!!
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            say("Membuka $label.", "Opening $label.", true)
        } catch (e: Exception) {
            say("Gagal membuka $label.", "I couldn't open $label.", false)
        }
    }
}
