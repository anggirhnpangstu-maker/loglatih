package com.loglatih.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.ui.components.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel

/**
 * Layar pengaturan server. Muncul otomatis bila aplikasi gagal terhubung ke API,
 * atau dibuka dari layar masuk dan Pengaturan.
 */
@Composable
fun ServerScreen(vm: MainViewModel, st: AppState) {
    var url by remember { mutableStateOf(vm.serverUrl()) }
    var key by remember { mutableStateOf(vm.serverKey()) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text("Server", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            MutedText("Data aplikasi disimpan di database MySQL pada XAMPP lewat API PHP.", fontSize = 14)
            Spacer(Modifier.height(16.dp))

            st.serverError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
            }

            OutlinedTextField(
                value = url, onValueChange = { url = it },
                label = { Text("Alamat API") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = { key = it },
                label = { Text("Kunci API") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            MutedText(
                "Emulator: http://10.0.2.2/loglatih/api/\n" +
                    "HP asli: http://IP-LAPTOP/loglatih/api/ (contoh http://192.168.1.5/loglatih/api/). " +
                    "HP dan laptop harus satu Wi-Fi, Apache dan MySQL di XAMPP menyala. " +
                    "Kunci API harus sama dengan api_key di api/config.php.",
                Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            AppButton("Simpan dan hubungkan", { vm.saveServer(url, key) }, Modifier.fillMaxWidth())
            if (st.serverError != null) {
                TextButton(onClick = { vm.retryLoad() }, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally)) {
                    Text("Coba lagi dengan pengaturan tersimpan")
                }
            }
            if (st.serverError == null && st.showServer) {
                TextButton(onClick = { vm.showServerSettings(false) }, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally)) {
                    Text("Kembali")
                }
            }
        }
    }
}
