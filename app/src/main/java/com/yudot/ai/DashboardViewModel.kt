package com.yudot.ai

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.speech.SpeechRecognizer
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*

enum class AiState(val label: String) {
    Standby("Siap"), Listening("Mendengarkan"), Processing("Memproses"), Success("Berhasil"), Off("Nonaktif")
}
data class Message(val fromUser: Boolean, val text: String, val private: Boolean = false)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    var state by mutableStateOf(AiState.Standby); private set
    var online by mutableStateOf(false); private set
    val messages = mutableStateListOf<Message>()
    private var job: Job? = null
    private val store = Store(app)
    var hasKey by mutableStateOf(store.apiKey.isNotEmpty()); private set
    fun saveKey(key: String) { store.apiKey = key; hasKey = store.apiKey.isNotEmpty() }
    private val voice = Voice(app)
    var heard by mutableStateOf(""); private set
    var english by mutableStateOf(false)
    var muted by mutableStateOf(false); private set
    private val lang get() = if (english) "en-US" else "id-ID"
    private val network = app.getSystemService(ConnectivityManager::class.java)
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
            viewModelScope.launch { online = c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) }
        }
        override fun onLost(n: Network) { viewModelScope.launch { online = false } }
    }

    init {
        network.registerDefaultNetworkCallback(callback)
        messages.addAll(store.load())
        viewModelScope.launch { snapshotFlow { messages.toList() }.collect { store.save(it) } }
    }
    override fun onCleared() { voice.release(); network.unregisterNetworkCallback(callback) }

    fun listen() {
        if (state == AiState.Off) return
        job?.cancel()
        heard = ""
        state = AiState.Listening
        val started = voice.listen(lang, { heard = it }, { heard = ""; if (it.isBlank()) fail(SpeechRecognizer.ERROR_NO_MATCH) else send(it) }, ::fail)
        if (!started) { state = AiState.Standby; say("Pengenalan suara tidak tersedia. Aktifkan atau perbarui aplikasi Google.") }
    }
    private fun fail(code: Int) {
        heard = ""
        state = AiState.Standby
        say(when (code) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Saya tidak menangkapnya. Ketuk Mikrofon dan ulangi."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Jaringan bermasalah. Periksa internet lalu coba lagi."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon ditolak. Periksa izin aplikasi ini dan aplikasi Google."
            SpeechRecognizer.ERROR_AUDIO -> "Mikrofon tidak bisa dipakai. Tutup aplikasi lain yang memakainya."
            else -> "Suara gagal diproses (kode $code). Coba lagi."
        })
    }
    fun say(text: String) {
        messages.add(Message(false, text))
        if (!muted) voice.speak(text, "id-ID")
    }
    fun toggleMute() { muted = !muted; if (muted) voice.silence() }
    private fun halt() { ScreenReader.instance?.cancel(); job?.cancel(); voice.cancel(); voice.silence(); heard = "" }

    fun send(input: String) {
        val text = input.trim()
        if (text.isEmpty() || state == AiState.Off) return
        halt()
        messages.add(Message(true, text))
        job = viewModelScope.launch {
            state = AiState.Processing
            delay(400)
            var ok = true
            val command = Commands.normalize(text)
            val launched = AppLauncher.handle(getApplication(), command, english)
            if (launched != null) ok = launched.second
            val screen = Regex("\\b(baca|bacakan|jelaskan|lihat) (isi )?layar|read (the )?screen").containsMatchIn(command)
            val reader = ScreenReader.instance
            if (screen) {
                ok = reader != null
                reader?.readLater { result ->
                    messages.add(Message(false, result, true))
                    if (!muted) voice.speak(result.take(600), "id-ID")
                }
            }
            val reply = when {
                screen -> if (reader != null) "Buka aplikasi yang mau dibaca. Saya baca dalam 5 detik."
                    else "Baca layar belum aktif. Buka Pengaturan Yudot, lalu ketuk Aktifkan baca layar."
                launched != null -> launched.first
                Regex("baterai|battery", RegexOption.IGNORE_CASE).containsMatchIn(command) -> {
                    val b = getApplication<Application>().getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val level = b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    if (english) "Your battery is at $level percent." else "Baterai HP Anda $level persen."
                }
                Regex("\\b(jam|pukul|time)\\b", RegexOption.IGNORE_CASE).containsMatchIn(command) -> {
                    val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
                    if (english) "It is $now." else "Sekarang pukul $now."
                }
                hasKey -> {
                    val answer = Brain.ask(store.apiKey, messages.filter { !it.private }, english)
                    ok = answer.second
                    val wanted = if (answer.first.startsWith("BUKA:")) answer.first.removePrefix("BUKA:").trim().lowercase() else null
                    val done = wanted?.let { AppLauncher.handle(getApplication(), "buka $it", english) }
                    if (done != null) { ok = done.second; done.first } else answer.first
                }
                else -> {
                    ok = false
                    "Perintah belum dikenali. Untuk tanya bebas, isi API key AI di Pengaturan."
                }
            }
            messages.add(Message(false, reply, launched != null && "\n" in reply))
            if (!muted) voice.speak(reply.take(600), lang)
            if (ok) { state = AiState.Success; delay(1500) }
            state = AiState.Standby
        }
    }
    fun stop() { halt(); if (state != AiState.Off) state = AiState.Standby }
    fun toggle() { halt(); state = if (state == AiState.Off) AiState.Standby else AiState.Off }
}
