package com.loglatih.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Gamification
import com.loglatih.domain.Logic
import com.loglatih.ui.components.*
import com.loglatih.viewmodel.AppState
import com.loglatih.viewmodel.MainViewModel
import java.time.LocalDate
import java.util.Locale

/** Profil: identitas akun, level Bimo, statistik, tantangan, lencana, dan peta aktivitas. */
@Composable
fun ProfileScreen(vm: MainViewModel, st: AppState, onSettings: () -> Unit, onHistory: () -> Unit) {
    val today = remember { LocalDate.now() }
    val user = st.currentUser
    val sessions = st.sessions
    val sets = st.sets
    val records = st.records
    val info = Gamification.level(Gamification.xp(sessions, sets, records))
    val badges = Gamification.lencana(sessions, sets, records, today)
    val challenges = Gamification.tantangan(sessions, sets, records, st.settings, today)
    val streak = Logic.streakWeeks(sessions, today)
    val volume = String.format(Locale("id", "ID"), "%,.0f", Logic.sessionVolume(sets))

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Akun saya", "Profil") }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bimo(BimoPose.THUMB, 96.dp, level = info.level)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(user?.nama ?: "", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        MutedText("@${user?.username ?: ""}", fontSize = 13)
                        MutedText("Bergabung ${user?.dibuat ?: ""}")
                    }
                }
            }
        }
        item { LevelCard(info) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("${sessions.size}", "Sesi", Modifier.weight(1f))
                StatBox(volume, "Total kg", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("${records.size}", "Rekor", Modifier.weight(1f))
                StatBox("$streak", "Streak minggu", Modifier.weight(1f))
            }
        }
        item { ChallengeCard(challenges) }
        item { Text("Lencana", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        item { BadgeGrid(badges) }
        item {
            AppCard {
                MutedText("Peta aktivitas")
                Spacer(Modifier.height(8.dp))
                ActivityHeatmap(Logic.activeDates(sessions), today)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton("Riwayat", onHistory, Modifier.weight(1f), filled = false)
                AppButton("Pengaturan", onSettings, Modifier.weight(1f))
            }
        }
        item { AppButton("Keluar", { vm.logout() }, Modifier.fillMaxWidth(), filled = false) }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier) {
    AppCard(modifier) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        MutedText(label)
    }
}
