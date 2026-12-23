package com.loglatih.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Logic
import com.loglatih.model.MuscleGroup
import com.loglatih.ui.components.*
import com.loglatih.ui.theme.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel

@Composable
fun PickerScreen(vm: MainViewModel, st: AppState, onStart: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    val list = st.exercises.filter {
        (filter == null || it.otot.name == filter) && it.nama.contains(query.trim(), ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenHeader("Tambah ke sesi", "Pilih Gerakan") { Bimo(BimoPose.CLIP, 60.dp) }
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text("Cari gerakan") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { AppChip("Semua", filter == null) { filter = null } }
            items(MuscleGroup.values().toList()) { m -> AppChip(m.label, filter == m.name) { filter = m.name } }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { e ->
                val selected = e.id in st.selectedIds
                val last = st.sets.lastOrNull { it.exerciseId == e.id }
                AppCard(outline = if (selected) Lime else null, onClick = { vm.toggleSelect(e.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.nama, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            MutedText(e.otot.label + (last?.let { " · terakhir ${Logic.kg(it.beban)} ${e.satuan}" } ?: " · baru"))
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(if (selected) Lime else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text(if (selected) "✓" else "+", color = if (selected) Ink else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
            }
            item { AppButton("+ Gerakan baru", { showDialog = true }, Modifier.fillMaxWidth(), filled = false) }
        }
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${st.selectedIds.size} gerakan dipilih", fontWeight = FontWeight.Bold)
                    MutedText(st.selectedIds.mapNotNull { id -> st.exercises.firstOrNull { it.id == id }?.nama }.joinToString().ifEmpty { "Belum ada" })
                }
                AppButton("Mulai", { vm.beginSession(); onStart() }, Modifier.width(110.dp), enabled = st.selectedIds.isNotEmpty())
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showDialog) NewExerciseDialog(onDismiss = { showDialog = false }) { n, o -> vm.addCustomExercise(n, o); showDialog = false }
}

@Composable
private fun NewExerciseDialog(onDismiss: () -> Unit, onSave: (String, MuscleGroup) -> Unit) {
    var name by remember { mutableStateOf("") }
    var otot by remember { mutableStateOf(MuscleGroup.DADA) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gerakan baru") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nama gerakan") })
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MuscleGroup.values().forEach { m -> AppChip(m.label, otot == m) { otot = m } }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, otot) }, enabled = name.isNotBlank()) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
