package com.loglatih.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.LevelInfo
import com.loglatih.domain.Lencana
import com.loglatih.domain.Logic
import com.loglatih.domain.Tantangan
import com.loglatih.ui.theme.Ink
import com.loglatih.ui.theme.Lime
import com.loglatih.ui.theme.RingGreen
import java.time.LocalDate

/** Kartu level: Bimo berevolusi (ikat kepala di level 3, bintang di level 5) dan bar XP. */
@Composable
fun LevelCard(info: LevelInfo) {
    val progress by animateFloatAsState(info.progress, tween(800), label = "xp")
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Bimo(BimoPose.WAVE, 64.dp, level = info.level)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Level ${info.level} · ${info.title}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                MutedText("${info.xp} XP · ${info.xpForNext - info.xpIntoLevel} XP lagi ke level berikutnya")
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = RingGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChallengeCard(items: List<Tantangan>) {
    AppCard {
        Text("Tantangan minggu ini", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        items.forEach { t ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(if (t.done) Lime else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) { if (t.done) Text("✓", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { t.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = RingGreen,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    MutedText(t.label)
                }
            }
        }
    }
}

/** Lencana dua kolom; yang belum terbuka tampil redup. */
@Composable
fun BadgeGrid(items: List<Lencana>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { b ->
                    AppCard(Modifier.weight(1f).alpha(if (b.unlocked) 1f else 0.45f)) {
                        Text((if (b.unlocked) "✓ " else "") + b.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        MutedText(b.desc)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Peta aktivitas: satu kotak per hari, hijau bila ada sesi. Jumlah minggu menyesuaikan lebar layar. */
@Composable
fun ActivityHeatmap(active: Set<LocalDate>, today: LocalDate) {
    val off = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val gap = 4.dp.toPx()
        val cell = (size.height - gap * 6) / 7
        val weeks = ((size.width + gap) / (cell + gap)).toInt().coerceAtLeast(1)
        val start = Logic.weekStart(today).minusWeeks((weeks - 1).toLong())
        for (w in 0 until weeks) {
            for (d in 0 until 7) {
                val date = start.plusDays((w * 7 + d).toLong())
                if (date.isAfter(today)) continue
                drawRoundRect(
                    if (date in active) Lime else off,
                    Offset(w * (cell + gap), d * (cell + gap)),
                    Size(cell, cell),
                    CornerRadius(3.dp.toPx())
                )
            }
        }
    }
}
