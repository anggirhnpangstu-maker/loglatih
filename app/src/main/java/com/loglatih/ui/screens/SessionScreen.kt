package com.loglatih.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Logic
import com.loglatih.ui.components.*
import com.loglatih.ui.theme.*
import com.loglatih.util.shareText
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel
import java.time.LocalDate

@Composable
fun SessionScreen(
    vm: MainViewModel, st: AppState,
    onPick: () -> Unit, onFinished: () -> Unit, onSettings: () -> Unit
) {
    val sid = st.currentSessionId
    val exId = st.selectedIds.getOrNull(st.activeIdx)
    val ctx = LocalContext.current
    var showWarmup by rememberSaveable { mutableStateOf(false) }

    if (sid == null || exId == null) {
        EmptySession(onPick)
    } else {
        val exercise = st.exercises.firstOrNull { it.id == exId }
        val name = exercise?.nama ?: exId
        val unit = exercise?.satuan ?: "kg"
        val settings = st.settings
        val step = if (unit == "kg") settings.kenaikanBeban else 1.0
        val sessions = st.sessions
        val sets = st.sets
        val mySets = sets.filter { it.sessionId == sid && it.exerciseId == exId }.sortedBy { it.setKe }
        val suggestion = Logic.suggestLoad(exId, sessions, sets, settings, sid, st.energi)
        val days = Logic.daysSinceLastSession(sessions.filter { it.id != sid }, LocalDate.now())
        val warmup = if (unit == "kg") Logic.warmup(st.beban) else emptyList()

        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { ScreenHeader("Sesi hari ini", name) }
            item { TipBanner(BimoPose.LIFT, "Set ke-${mySets.size + 1}. Kamu pasti bisa, semangat!") }
            if (st.selectedIds.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(st.selectedIds) { i, id ->
                            AppChip(st.exercises.firstOrNull { it.id == id }?.nama ?: id, i == st.activeIdx) { vm.setActive(i) }
                        }
                    }
                }
            }
            item {
                AppCard {
                    Text("Kesiapan hari ini", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    MutedText(
                        when {
                            days == null -> "Ini sesi pertamamu. Mulai ringan dan fokus ke teknik."
                            days == 0 -> "Kamu sudah berlatih hari ini."
                            days >= 4 -> "Sudah istirahat $days hari. Tubuh segar, mulai dengan beban normal."
                            else -> "Terakhir berlatih $days hari lalu."
                        },
                        fontSize = 13
                    )
                    Spacer(Modifier.height(8.dp))
                    MutedText("Energi")
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Rendah", 2 to "Normal", 3 to "Tinggi").forEach { (v, label) ->
                            AppChip(label, st.energi == v) { vm.setEnergi(v) }
                        }
                    }
                    if (st.energi == 1) MutedText("Energi rendah: saran beban dikurangi 8%.")
                }
            }
            if (st.restSeconds > 0) {
                item {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(st.restSeconds.toFloat() / st.restTotal.coerceAtLeast(1), "%d:%02d".format(st.restSeconds / 60, st.restSeconds % 60), color = Teal)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                MutedText("Istirahat antar set")
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppChip("+15 dtk", false) { vm.addRest(15) }
                                    AppChip("Lewati", false) { vm.skipRest() }
                                }
                            }
                        }
                    }
                }
            }
            if (suggestion != null) {
                item { MutedText("Saran: ${Logic.kg(suggestion.bebanSaran)} $unit. ${suggestion.alasan}", fontSize = 13) }
            }
            item {
                AppCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        RoundButton("−", { vm.changeBeban(-step) })
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(Logic.kg(st.beban), fontSize = 40.sp, fontWeight = FontWeight.Bold)
                            MutedText(unit)
                        }
                        RoundButton("+", { vm.changeBeban(step) }, filled = true)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        RoundButton("−", { vm.changeReps(-1) })
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${st.reps}", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            MutedText("repetisi")
                        }
                        RoundButton("+", { vm.changeReps(1) }, filled = true)
                    }
                }
            }
            item { AppButton("Catat set ${mySets.size + 1}", { vm.logSet() }, Modifier.fillMaxWidth()) }
            st.recordMessage?.let { msg -> item { RecordBanner(msg) } }
            if (warmup.isNotEmpty()) {
                item {
                    AppCard(onClick = { showWarmup = !showWarmup }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pemanasan menuju ${Logic.kg(st.beban)} $unit", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            MutedText(if (showWarmup) "Tutup" else "Lihat")
                        }
                        if (showWarmup) {
                            Spacer(Modifier.height(6.dp))
                            warmup.forEach { (w, reps) ->
                                MutedText("${Logic.kg(w)} $unit × $reps", fontSize = 13)
                            }
                        }
                    }
                }
            }
            item { MusicCard(settings, onSettings) }
            itemsIndexed(mySets) { _, s ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
                            Text("✓", color = Ink, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Set ${s.setKe}: ${Logic.kg(s.beban)} $unit × ${s.repetisi}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        MutedText("1RM ${Logic.kg(Math.round(s.est1RM * 10) / 10.0)}")
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Hapus", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.pressable { vm.deleteSet(s.id) }.padding(4.dp)
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Bagikan", {
                        val current = sessions.firstOrNull { it.id == sid }
                        if (current != null) shareText(ctx, Logic.sessionSummary(st.currentUser?.nama ?: "", current, sets, st.exercises))
                    }, Modifier.weight(1f), filled = false)
                    AppButton("Selesai Sesi", { vm.finishSession(); onFinished() }, Modifier.weight(1f))
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun EmptySession(onPick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Bimo(BimoPose.LIFT, 140.dp)
        Spacer(Modifier.height(16.dp))
        Text("Belum ada sesi berjalan", fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        MutedText("Pilih gerakan dulu, lalu mulai mencatat set.", fontSize = 14)
        Spacer(Modifier.height(20.dp))
        AppButton("Pilih gerakan", onPick, Modifier.fillMaxWidth())
    }
}
