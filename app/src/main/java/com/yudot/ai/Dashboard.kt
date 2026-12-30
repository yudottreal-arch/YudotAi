package com.yudot.ai

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private fun Modifier.glass() = background(Color.White.copy(alpha = .06f), RoundedCornerShape(18.dp))
    .border(1.dp, Cyan.copy(alpha = .25f), RoundedCornerShape(18.dp))

@Composable
fun Dashboard(vm: DashboardViewModel = viewModel()) {
    var input by rememberSaveable { mutableStateOf("") }
    var settings by rememberSaveable { mutableStateOf(false) }
    var lowPower by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var explain by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) vm.listen() else vm.say("Izin mikrofon belum diberikan. Aktifkan di Setelan > Aplikasi > YUDOT AI > Izin.")
    }
    val mic = {
        if (vm.state == AiState.Listening) vm.stop()
        else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.listen()
        else explain = true
    }
    val submit = { if (vm.state != AiState.Off) { vm.send(input); input = "" } }

    Column(Modifier.fillMaxSize().background(Night).safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("YUDOT AI", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(if (vm.online) "Internet tersambung" else "Tidak ada internet",
                    color = if (vm.online) Cyan else Color(0xFFFFB454), fontSize = 12.sp)
            }
            IconButton({ settings = true }) { Icon(Icons.Default.Settings, "Pengaturan", tint = Cyan) }
        }
        AiOrb(vm.state, lowPower)
        Text(vm.state.label, color = Color.White)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp).glass().padding(12.dp),
            reverseLayout = true, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.messages.asReversed()) {
                Text((if (it.fromUser) "Anda: " else "Yudot: ") + it.text,
                    color = if (it.fromUser) Cyan else Color.White)
            }
            if (vm.messages.isEmpty()) item { Text("Coba ketik: berapa baterai HP saya?", color = Color.LightGray) }
        }
        if (vm.state == AiState.Listening) Text("Mikrofon aktif: " + vm.heard.ifEmpty { "silakan bicara" }, color = Cyan)
        OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("Ketik perintah") }, singleLine = true, enabled = vm.state != AiState.Off,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { submit() }))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton({ mic() }, enabled = vm.state != AiState.Off) { Text(if (vm.state == AiState.Listening) "Matikan mik" else "Mikrofon") }
            OutlinedButton(vm::stop) { Text("Hentikan") }
            Button({ submit() }, enabled = vm.state != AiState.Off) { Text("Kirim") }
        }
    }
    if (explain) AlertDialog(
        onDismissRequest = { explain = false },
        title = { Text("Izin mikrofon") },
        text = { Text("Mikrofon hanya aktif setelah Anda mengetuk tombolnya. Suara diproses oleh layanan pengenalan suara HP (misalnya Google), yang bisa mengirimnya lewat internet.") },
        confirmButton = { TextButton({ explain = false; permission.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Lanjut") } },
        dismissButton = { TextButton({ explain = false }) { Text("Batal") } })
    if (settings) AlertDialog(
        onDismissRequest = { settings = false },
        title = { Text("Pengaturan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("AI: " + if (vm.hasKey) "aktif" else "belum ada API key")
                Text("Pertanyaan bebas dan riwayat terbaru dikirim ke Google Gemini. Jangan tulis data rahasia.", fontSize = 12.sp)
                OutlinedTextField(key, { key = it }, label = { Text("API key Gemini") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation())
                Row {
                    TextButton({ vm.saveKey(key); key = "" }, enabled = key.isNotBlank()) { Text("Simpan key") }
                    TextButton({ vm.saveKey("") }, enabled = vm.hasKey) { Text("Hapus key") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("AI aktif", Modifier.weight(1f)); Switch(vm.state != AiState.Off, { vm.toggle() })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mode hemat baterai", Modifier.weight(1f)); Switch(lowPower, { lowPower = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Suara balasan", Modifier.weight(1f)); Switch(!vm.muted, { vm.toggleMute() })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bahasa Inggris", Modifier.weight(1f)); Switch(vm.english, { vm.english = it })
                }
                Text("Baca layar: " + if (ScreenReader.instance != null) "aktif" else "belum aktif")
                Text("Izin Aksesibilitas membuat Yudot bisa melihat isi layar. Yudot hanya membacanya saat Anda memintanya.", fontSize = 12.sp)
                TextButton({ settings = false; context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Aktifkan baca layar") }
                TextButton({ vm.messages.clear() }) { Text("Hapus riwayat") }
            }
        },
        confirmButton = { TextButton({ settings = false }) { Text("Tutup") } })
}
