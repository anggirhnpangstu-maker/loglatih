package com.loglatih.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Logic
import com.loglatih.model.WorkoutSession
import com.loglatih.ui.components.*
import com.loglatih.ui.theme.*
import com.loglatih.util.shareText
import com.loglatih.viewmodel.AppState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(st: AppState) {
    val ctx = LocalContext.current
    val allSets = st.sets
    val sessions = st.sessions.sortedWith(compareByDescending<WorkoutSession> { it.tanggal }.thenByDescending { it.id })
    val locale = Locale("id", "ID")
    val totalVolume = Logic.sessionVolume(allSets)

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("${sessions.size} sesi tercatat", "Riwayat") { Bimo(BimoPose.READ, 72.dp) } }
        if (sessions.isEmpty()) {
            item { TipBanner(BimoPose.READ, "Belum ada riwayat. Selesaikan satu sesi dan catatannya muncul di sini.") }
        }
        items(sessions, key = { it.id }) { s ->
            val sets = allSets.filter { it.sessionId == s.id }
            val date = LocalDate.parse(s.tanggal)
            val names = sets.map { it.exerciseId }.distinct().mapNotNull { id -> st.exercises.firstOrNull { it.id == id }?.nama }
            val isPr = sets.any { set -> st.records.any { r -> r.exerciseId == set.exerciseId && r.tanggal == s.tanggal && Math.abs(r.est1RM - set.est1RM) < 1e-6 } }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${date.dayOfMonth}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        MutedText(date.format(DateTimeFormatter.ofPattern("MMM", locale)))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(names.joinToString().ifEmpty { "Sesi latihan" }, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        MutedText("${names.size} gerakan · ${s.durasiMenit} menit · ${String.format(locale, "%,.0f", Logic.sessionVolume(sets))} kg")
                        Text(
                            "Bagikan", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.pressable {
                                shareText(ctx, Logic.sessionSummary(st.currentUser?.nama ?: "", s, allSets, st.exercises))
                            }.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    if (isPr) {
                        Text(
                            "PR", color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Lime).padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        if (sessions.isNotEmpty()) {
            item {
                AppCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Summary("${sessions.size}", "Sesi")
                        Summary(String.format(locale, "%,.0f", totalVolume), "Total kg")
                        Summary("${st.records.size}", "Rekor")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun Summary(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        MutedText(label)
    }
}
