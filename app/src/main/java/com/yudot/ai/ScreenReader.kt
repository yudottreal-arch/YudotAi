package com.yudot.ai

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Membaca layar hanya saat diminta. Tidak menyimpan atau mengirim apa pun. */
class ScreenReader : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); instance = null; super.onDestroy() }

    fun readLater(done: (String) -> Unit) {
        cancel()
        handler.postDelayed({ done(read()) }, 5000)
    }
    fun cancel() = handler.removeCallbacksAndMessages(null)

    private fun read(): String {
        val root = rootInActiveWindow ?: return "Layar ini tidak bisa dibaca."
        if (root.packageName == packageName) return "Yang terbuka masih Yudot. Ulangi perintah, lalu pindah ke aplikasi lain dalam 5 detik."
        val lines = LinkedHashSet<String>()
        fun walk(n: AccessibilityNodeInfo?) {
            if (n == null || lines.size >= 40 || n.isPassword) return
            if (n.isVisibleToUser) {
                val t = (n.text ?: n.contentDescription)?.toString()?.trim()
                if (!t.isNullOrEmpty()) lines.add(if (n.isClickable) "Tombol: $t" else t)
            }
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(root)
        return if (lines.isEmpty()) "Tidak ada teks yang bisa dibaca di layar." else "Isi layar:\n" + lines.joinToString("\n")
    }

    companion object { var instance: ScreenReader? = null; private set }
}
