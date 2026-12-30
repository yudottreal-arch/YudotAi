package com.yudot.ai

/** Menyeragamkan kata yang mirip menjadi perintah baku. */
object Commands {
    private val fillers = Regex("\\b(yu dot|yudot|yudo|tolong|coba|dong|deh|ya|yah|please|bisa|kamu|saya|aku|mau|ingin|can you)\\b")
    private val verbs = Regex("^(bukain|bukakan|bukakah|bukak|buk|jalankan|jalanin|masuk ke|masuk|masukin|open|launch|start)\\b")
    private val aliases = mapOf(
        "wa" to "whatsapp", "wasap" to "whatsapp", "watsap" to "whatsapp", "watsapp" to "whatsapp",
        "yt" to "youtube", "yutub" to "youtube", "yutup" to "youtube",
        "ig" to "instagram", "insta" to "instagram", "fb" to "facebook",
        "setting" to "pengaturan", "seting" to "pengaturan", "kamra" to "kamera")

    fun normalize(input: String): String {
        var t = input.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(fillers, " ").replace(Regex("\\s+"), " ").trim()
        t = t.replace(verbs, "buka")
        if (t.startsWith("buka ")) {
            val name = t.removePrefix("buka ").removePrefix("aplikasi ").removeSuffix(" aplikasi")
            return "buka " + (aliases[name] ?: name)
        }
        return t.replace(Regex("\\b(batere|baterei|batre|batrai|batrei)\\b"), "baterai")
            .replace(Regex("\\bwaktu\\b"), "jam")
    }

    fun distance(a: String, b: String): Int {
        var row = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val next = IntArray(b.length + 1)
            next[0] = i
            for (j in 1..b.length)
                next[j] = minOf(next[j - 1] + 1, row[j] + 1, row[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            row = next
        }
        return row[b.length]
    }
}
