package com.loglatih.ui.components

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.model.AppSettings
import com.loglatih.music.Music

/** Kartu musik latihan: buka aplikasi atau playlist tertaut, dan kendalikan pemutaran aplikasi musik apa pun. */
@Composable
fun MusicCard(settings: AppSettings, onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    val linked = settings.musicApp.isNotBlank() || settings.playlistUrl.isNotBlank()
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Musik latihan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val label = if (linked) {
                    settings.musicLabel.ifBlank { "Aplikasi musik" } + (if (settings.playlistUrl.isNotBlank()) " · playlist tertaut" else "")
                } else "Belum tertaut. Atur di Pengaturan."
                MutedText(label)
            }
            AppChip(if (linked) "Putar" else "Atur", true) {
                if (!linked) onOpenSettings()
                else if (!Music.open(ctx, settings)) {
                    Toast.makeText(ctx, "Tidak bisa membuka musik. Cek tautan di Pengaturan.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppChip("Sebelumnya", false) { Music.control(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            AppChip("Putar/Jeda", false) { Music.control(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            AppChip("Lanjut", false) { Music.control(ctx, KeyEvent.KEYCODE_MEDIA_NEXT) }
        }
    }
}
