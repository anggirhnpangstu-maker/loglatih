package com.loglatih.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.loglatih.domain.Logic
import com.loglatih.music.Music
import com.loglatih.ui.components.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel

@Composable
fun SettingsScreen(vm: MainViewModel, st: AppState) {
    val s = st.settings
    val ctx = LocalContext.current
    val installed = remember { Music.installed(ctx) }
    var confirmReset by remember { mutableStateOf(false) }
    var editNama by remember { mutableStateOf(false) }
    var editPass by remember { mutableStateOf(false) }
    var playlist by remember(s.playlistUrl) { mutableStateOf(s.playlistUrl) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("LogLatih", "Pengaturan") { Bimo(BimoPose.WRENCH, 72.dp) } }
        item {
            AppCard {
                MutedText("Akun")
                Text(st.currentUser?.nama ?: "", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                MutedText("@${st.currentUser?.username ?: ""}", fontSize = 13)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Ubah nama", { editNama = true }, Modifier.weight(1f), filled = false)
                    AppButton("Ganti password", { vm.clearAuthError(); editPass = true }, Modifier.weight(1f), filled = false)
                }
                Spacer(Modifier.height(8.dp))
                AppButton("Keluar", { vm.logout() }, Modifier.fillMaxWidth(), filled = false)
            }
        }
        item {
            StepperCard("Sesi per minggu", "${s.targetSesiMingguan}",
                { vm.updateSettings(s.copy(targetSesiMingguan = (s.targetSesiMingguan - 1).coerceAtLeast(1))) },
                { vm.updateSettings(s.copy(targetSesiMingguan = (s.targetSesiMingguan + 1).coerceAtMost(7))) })
        }
        item {
            StepperCard("Naik beban (kg)", Logic.kg(s.kenaikanBeban),
                { vm.updateSettings(s.copy(kenaikanBeban = (s.kenaikanBeban - 1.25).coerceAtLeast(1.25))) },
                { vm.updateSettings(s.copy(kenaikanBeban = (s.kenaikanBeban + 1.25).coerceAtMost(10.0))) })
        }
        item {
            StepperCard("Target repetisi", "${s.targetRepetisi}",
                { vm.updateSettings(s.copy(targetRepetisi = (s.targetRepetisi - 1).coerceAtLeast(1))) },
                { vm.updateSettings(s.copy(targetRepetisi = (s.targetRepetisi + 1).coerceAtMost(30))) })
        }
        item {
            AppCard {
                MutedText("Tema")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("sistem" to "Sistem", "terang" to "Terang", "gelap" to "Gelap").forEach { (key, label) ->
                        AppChip(label, s.tema == key) { vm.updateSettings(s.copy(tema = key)) }
                    }
                }
            }
        }
        item {
            AppCard {
                Text("Musik latihan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                MutedText("Tautkan aplikasi musik apa pun atau playlist favoritmu. Tombol Putar/Jeda, Lanjut, dan Sebelumnya di layar Sesi bekerja untuk aplikasi musik apa pun yang sedang memutar.", fontSize = 12)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    installed.forEach { app ->
                        AppChip(app.label, s.musicApp == app.pkg) { vm.updateSettings(s.copy(musicApp = app.pkg, musicLabel = app.label)) }
                    }
                    AppChip("Pilih saat dibuka", s.musicApp.isEmpty()) { vm.updateSettings(s.copy(musicApp = "", musicLabel = "")) }
                }
                if (installed.isEmpty()) MutedText("Tidak ada aplikasi musik dikenal yang terdeteksi. Tempel tautan playlist di bawah, aplikasi yang cocok akan terbuka.", fontSize = 12)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = playlist, onValueChange = { playlist = it }, singleLine = true,
                    label = { Text("Tautan playlist (opsional)") }, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Simpan tautan", { vm.updateSettings(s.copy(playlistUrl = playlist.trim())) }, Modifier.weight(1f))
                    AppButton("Uji", {
                        val test = s.copy(playlistUrl = playlist.trim())
                        if (!Music.open(ctx, test)) Toast.makeText(ctx, "Tidak bisa membuka. Cek tautan atau aplikasinya.", Toast.LENGTH_SHORT).show()
                    }, Modifier.weight(1f), filled = false)
                }
            }
        }
        item { AppButton("Isi data contoh (untuk demo)", { vm.loadDemoData() }, Modifier.fillMaxWidth()) }
        item { AppButton("Reset data saya", { confirmReset = true }, Modifier.fillMaxWidth(), filled = false) }
        item { AppButton("Pengaturan server", { vm.showServerSettings(true) }, Modifier.fillMaxWidth(), filled = false) }
        item { Spacer(Modifier.height(8.dp)) }
    }

    LaunchedEffect(st.notice) {
        st.notice?.let {
            Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
            editPass = false
            vm.clearNotice()
        }
    }
    if (editPass) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editPass = false; vm.clearAuthError() },
            title = { Text("Ganti password") },
            text = {
                Column {
                    OutlinedTextField(
                        value = oldPass, onValueChange = { oldPass = it }, singleLine = true,
                        label = { Text("Password lama") }, visualTransformation = PasswordVisualTransformation()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPass, onValueChange = { newPass = it }, singleLine = true,
                        label = { Text("Password baru (min 6)") }, visualTransformation = PasswordVisualTransformation()
                    )
                    st.authError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.changePassword(oldPass, newPass) }, enabled = !st.busy && oldPass.isNotEmpty() && newPass.isNotEmpty()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editPass = false; vm.clearAuthError() }) { Text("Batal") } }
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset data?") },
            text = { Text("Semua sesi, set, dan rekor akunmu akan dihapus. Akun dan pengaturan tetap ada.") },
            confirmButton = { TextButton(onClick = { vm.resetMyData(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Batal") } }
        )
    }
    if (editNama) {
        var draft by remember { mutableStateOf(st.currentUser?.nama ?: "") }
        AlertDialog(
            onDismissRequest = { editNama = false },
            title = { Text("Ubah nama") },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true, label = { Text("Nama tampilan") }) },
            confirmButton = { TextButton(onClick = { vm.updateNama(draft); editNama = false }, enabled = draft.isNotBlank()) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { editNama = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun StepperCard(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontSize = 14.sp)
            RoundButton("−", onMinus)
            Text(value, Modifier.width(56.dp), fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            RoundButton("+", onPlus, filled = true)
        }
    }
}
