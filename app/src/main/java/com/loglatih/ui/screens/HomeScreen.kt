package com.loglatih.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Gamification
import com.loglatih.domain.Logic
import com.loglatih.ui.components.*
import com.loglatih.ui.navigation.Routes
import com.loglatih.ui.theme.*
import com.loglatih.viewmodel.AppState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(st: AppState, onStartExercise: (String) -> Unit, onNavigate: (String) -> Unit) {
    val today = remember { LocalDate.now() }
    val sessions = st.sessions
    val sets = st.sets
    val records = st.records
    val settings = st.settings
    val weekly = Logic.weekly(sessions, sets, st.exercises, settings, today)
    val done = Logic.daysDone(sessions, today)
    val streak = Logic.streakWeeks(sessions, today)
    val level = Gamification.level(Gamification.xp(sessions, sets, records))
    val challenges = Gamification.tantangan(sessions, sets, records, settings, today)
    val lastEx = sets.lastOrNull()?.exerciseId
    val suggestion = lastEx?.let { Logic.suggestLoad(it, sessions, sets, settings) }
    val exName = st.exercises.firstOrNull { it.id == lastEx }?.nama
    val remaining = settings.targetSesiMingguan - weekly.jumlahSesi
    val nama = st.currentUser?.nama ?: ""
    val tip = if (remaining > 0) "Halo $nama! Tinggal $remaining sesi lagi buat capai target minggu ini." else "Target minggu ini tercapai. Mantap, $nama!"
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("id", "ID")))

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ScreenHeader(dateLabel, "Siap latihan?") {
                Box(Modifier.clip(RoundedCornerShape(16.dp)).background(AmberSoft).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Streak $streak minggu", color = AmberDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        item { TipBanner(BimoPose.WAVE, tip) }
        item { LevelCard(level) }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(weekly.jumlahSesi.toFloat() / settings.targetSesiMingguan.coerceAtLeast(1), "${weekly.jumlahSesi}/${settings.targetSesiMingguan}")
                    Spacer(Modifier.width(14.dp))
                    Column {
                        MutedText("Volume minggu ini")
                        AnimatedCount(weekly.totalVolume, " kg")
                        MutedText("${weekly.ototDilatih.size} kelompok otot dilatih")
                    }
                }
            }
        }
        item { ChallengeCard(challenges) }
        item {
            AppCard {
                Row(Modifier.fillMaxWidth()) {
                    "SSRKJSM".forEachIndexed { i, c ->
                        val on = i in done
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape)
                                    .background(if (on) Lime else MaterialTheme.colorScheme.surfaceVariant)
                                    .then(if (i == today.dayOfWeek.value - 1) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center
                            ) { if (on) Text("✓", color = Ink, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.height(4.dp))
                            MutedText(c.toString())
                        }
                    }
                }
            }
        }
        item {
            AppCard(outline = Lime) {
                Text("Saran hari ini", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (suggestion != null && exName != null) {
                    Text("$exName ${Logic.kg(suggestion.bebanSaran)} kg", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    MutedText(suggestion.alasan)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppButton("Terapkan", { onStartExercise(suggestion.exerciseId) }, Modifier.weight(2f))
                        AppButton("Ubah", { onNavigate(Routes.PICKER) }, Modifier.weight(1f), filled = false)
                    }
                } else {
                    Text("Belum ada saran", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    MutedText("Catat satu sesi dulu, nanti Bimo menyarankan beban berikutnya.")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile("Mulai Sesi", "Pilih gerakan", Modifier.weight(1f)) { onNavigate(Routes.PICKER) }
                Tile("Kalkulator", "Piringan", Modifier.weight(1f)) { onNavigate(Routes.CALC) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile("Riwayat", "${sessions.size} sesi", Modifier.weight(1f)) { onNavigate(Routes.HISTORY) }
                Tile("Profil", "Level dan lencana", Modifier.weight(1f)) { onNavigate(Routes.PROFILE) }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun Tile(title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        MutedText(sub)
    }
}
