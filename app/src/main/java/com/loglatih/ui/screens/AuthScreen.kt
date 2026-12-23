package com.loglatih.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.ui.components.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel

/** Layar masuk dan daftar akun. Akun dan datanya tersimpan di database server (API PHP + MySQL). */
@Composable
fun AuthScreen(vm: MainViewModel, st: AppState) {
    var register by rememberSaveable { mutableStateOf(st.users.isEmpty()) }
    var username by rememberSaveable { mutableStateOf("") }
    var nama by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Bimo(BimoPose.WAVE, 120.dp)
            Text("LogLatih", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            MutedText("Catat latihan, dapat saran beban otomatis.", fontSize = 14)
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = username, onValueChange = { username = it; vm.clearAuthError() },
                label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            if (register) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nama, onValueChange = { nama = it; vm.clearAuthError() },
                    label = { Text("Nama tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it; vm.clearAuthError() },
                label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            st.authError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(16.dp))
            AppButton(
                if (st.busy) "Memproses..." else if (register) "Buat akun" else "Masuk",
                { if (register) vm.register(username, nama, password) else vm.login(username, password) },
                Modifier.fillMaxWidth(), enabled = !st.busy
            )
            TextButton(onClick = { register = !register; vm.clearAuthError() }) {
                Text(if (register) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar")
            }
            Spacer(Modifier.height(8.dp))
            MutedText(
                "Akun tersimpan di server. Password tidak disimpan, hanya hash PBKDF2 dengan salt acak.",
                Modifier.fillMaxWidth()
            )
            TextButton(onClick = { vm.showServerSettings(true) }) { Text("Pengaturan server") }
        }
    }
}
