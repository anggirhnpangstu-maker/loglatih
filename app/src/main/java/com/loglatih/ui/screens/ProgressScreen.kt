package com.loglatih.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Logic
import com.loglatih.ui.components.*
import com.loglatih.ui.theme.*
import com.loglatih.viewmodel.AppState
import java.time.LocalDate

@Composable
fun ProgressScreen(st: AppState, onHistory: () -> Unit) {
    val today = remember { LocalDate.now() }
    val trainedIds = st.sets.map { it.exerciseId }.distinct()
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val exId = chosen?.takeIf { it in trainedIds } ?: trainedIds.firstOrNull()
    val points = exId?.let { Logic.progressPoints(it, st.sessions, st.sets) } ?: emptyList()
    val weekly = Logic.weekly(st.sessions, st.sets, st.exercises, st.settings, today)
    val streak = Logic.streakWeeks(st.sessions, today)
    val daily = Logic.dailyVolume(st.sessions, st.sets, today)
    val warnings = trainedIds.mapNotNull { Logic.plateau(it, st.sessions, st.sets, today) }
    val lineColor = MaterialTheme.colorScheme.onSurface

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Perkembangan latihan", "Progres") { Bimo(BimoPose.THUMB, 72.dp) } }
        if (trainedIds.isEmpty()) {
            item { TipBanner(BimoPose.THUMB, "Belum ada data. Catat satu sesi dulu, nanti grafiknya muncul di sini.") }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(trainedIds) { id ->
                        AppChip(st.exercises.firstOrNull { it.id == id }?.nama ?: id, id == exId) { chosen = id }
                    }
                }
            }
            item {
                AppCard {
                    MutedText("Estimasi 1RM")
                    Text(points.lastOrNull()?.let { "${Logic.kg(Math.round(it.second * 10) / 10.0)} kg" } ?: "-", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (points.size < 2) MutedText("Catat minimal 2 sesi untuk melihat grafik.", fontSize = 13)
                    else LineChart(points.map { it.second }, lineColor)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("${weekly.jumlahSesi}/${st.settings.targetSesiMingguan}", "Sesi", LimeSoft, Modifier.weight(1f))
                StatCard("${st.records.size}", "Rekor", AmberSoft, Modifier.weight(1f))
                StatCard("$streak", "Streak", CyanSoft, Modifier.weight(1f))
            }
        }
        item {
            AppCard {
                MutedText("Volume per hari minggu ini")
                Spacer(Modifier.height(8.dp))
                BarChart(daily)
                Row(Modifier.fillMaxWidth()) {
                    "SSRKJSM".forEach { c -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { MutedText(c.toString()) } }
                }
            }
        }
        items(warnings) { w ->
            AppCard(container = AmberSoft) {
                Text("Plateau: ${st.exercises.firstOrNull { it.id == w.exerciseId }?.nama ?: ""}", color = AmberDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(w.saran, color = Ink, fontSize = 14.sp)
            }
        }
        item { AppButton("Lihat riwayat", onHistory, Modifier.fillMaxWidth(), filled = false) }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatCard(value: String, label: String, color: Color, modifier: Modifier) {
    AppCard(modifier, container = color) {
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Text(label, color = Ink.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

/** Grafik garis yang tergambar bertahap. */
@Composable
private fun LineChart(values: List<Double>, color: Color) {
    val anim = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { anim.snapTo(0f); anim.animateTo(1f, tween(900)) }
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val minV = values.min(); val maxV = values.max()
        val range = if (maxV - minV > 0) maxV - minV else 1.0
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = size.width * i / (values.size - 1)
            val y = size.height * 0.1f + size.height * 0.8f * (1f - ((v - minV) / range).toFloat())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val measure = PathMeasure()
        measure.setPath(path, false)
        val out = Path()
        measure.getSegment(0f, measure.length * anim.value, out, true)
        drawPath(out, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val tip = measure.getPosition(measure.length * anim.value)
        drawCircle(Lime, 7.dp.toPx(), tip)
        drawCircle(color, 7.dp.toPx(), tip, style = Stroke(3.dp.toPx()))
    }
}

/** Diagram batang volume harian, tinggi batang naik bertahap. */
@Composable
private fun BarChart(values: List<Double>) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values) { anim.snapTo(0f); anim.animateTo(1f, tween(900)) }
    val bar = MaterialTheme.colorScheme.onSurface
    val base = MaterialTheme.colorScheme.surfaceVariant
    val todayIdx = LocalDate.now().dayOfWeek.value - 1
    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
        val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
        val slot = size.width / 7
        val w = slot * 0.6f
        values.forEachIndexed { i, v ->
            val h = (v / maxV).toFloat() * size.height * anim.value
            val x = slot * i + (slot - w) / 2
            drawRoundRect(base, Offset(x, size.height - 6.dp.toPx()), Size(w, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
            if (h > 0f) drawRoundRect(if (i == todayIdx) bar else Lime, Offset(x, size.height - h), Size(w, h), CornerRadius(6.dp.toPx()))
        }
    }
}
