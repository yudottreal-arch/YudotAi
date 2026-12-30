package com.yudot.ai

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*

enum class AiState(val label: String) {
    Standby("Siap"), Listening("Mendengarkan"), Processing("Memproses"), Success("Berhasil"), Off("Nonaktif")
}
data class Message(val fromUser: Boolean, val text: String)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    var state by mutableStateOf(AiState.Standby); private set
    var online by mutableStateOf(false); private set
    val messages = mutableStateListOf<Message>()
    private var job: Job? = null
    private val network = app.getSystemService(ConnectivityManager::class.java)
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
            viewModelScope.launch { online = c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) }
        }
        override fun onLost(n: Network) { viewModelScope.launch { online = false } }
    }

    init { network.registerDefaultNetworkCallback(callback) }
    override fun onCleared() = network.unregisterNetworkCallback(callback)

    fun send(input: String) {
        val text = input.trim()
        if (text.isEmpty() || state == AiState.Off) return
        job?.cancel()
        messages.add(Message(true, text))
        job = viewModelScope.launch {
            state = AiState.Processing
            delay(400)
            val ok = text.contains("baterai", true) || text.contains("battery", true)
            val reply = if (ok) {
                val level = getApplication<Application>().getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                "Baterai HP Anda ${level.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%."
            } else "Perintah ini belum bisa saya jalankan. Versi 0.1 baru bisa mengecek baterai."
            messages.add(Message(false, reply))
            if (ok) { state = AiState.Success; delay(1500) }
            state = AiState.Standby
        }
    }
    fun stop() { job?.cancel(); if (state != AiState.Off) state = AiState.Standby }
    fun toggle() { job?.cancel(); state = if (state == AiState.Off) AiState.Standby else AiState.Off }
    fun micInfo() { messages.add(Message(false, "Perintah suara belum aktif. Fitur ini dibuat di Tahap 2.")) }
}
