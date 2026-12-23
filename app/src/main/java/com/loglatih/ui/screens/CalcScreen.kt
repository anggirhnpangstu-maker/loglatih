package com.loglatih.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.domain.Logic
import com.loglatih.ui.components.*
import com.loglatih.ui.theme.Ink

private fun plateColor(w: Double): Color = when (w) {
    25.0 -> Color(0xFFE24B4A)
    20.0 -> Color(0xFF3B82F6)
    15.0 -> Color(0xFFEAB308)
    10.0 -> Color(0xFF22A06B)
    5.0 -> Color(0xFFB4B2A9)
    2.5 -> Color(0xFF444441)
    else -> Color(0xFFEF9F27)
}

private fun plateHeight(w: Double): Float = when (w) {
    25.0 -> 1f; 20.0 -> 0.9f; 15.0 -> 0.78f; 10.0 -> 0.66f; 5.0 -> 0.5f; 2.5 -> 0.4f; else -> 0.32f
}

@Composable
fun CalcScreen() {
    var target by rememberSaveable { mutableStateOf(62.5) }
    val bar = 20.0
    val (plates, leftover) = Logic.platesPerSide(target, bar)

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Barbel", "Kalkulator Piringan") }
        item { TipBanner(BimoPose.PLATE, "Aku hitungin piringannya. Tinggal tambah ya!") }
        item {
            AppCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MutedText("Target beban")
                    Text("${Logic.kg(target)} kg", fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppChip("−2,5", false) { target = (target - 2.5).coerceAtLeast(bar) }
                        AppChip("+2,5", true) { target += 2.5 }
                        AppChip("+5", false) { target += 5 }
                        AppChip("+10", false) { target += 10 }
                    }
                }
            }
        }
        item {
            val barColor = MaterialTheme.colorScheme.onSurfaceVariant
            AppCard {
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val cy = size.height / 2
                    drawRoundRect(barColor, Offset(size.width * 0.04f, cy - 4.dp.toPx()), Size(size.width * 0.92f, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
                    val pw = 12.dp.toPx()
                    val gap = 2.dp.toPx()
                    var left = size.width * 0.40f
                    var right = size.width * 0.60f
                    plates.forEach { (w, n) ->
                        repeat(n) {
                            val h = size.height * plateHeight(w)
                            left -= pw + gap
                            drawRoundRect(plateColor(w), Offset(left, cy - h / 2), Size(pw, h), CornerRadius(3.dp.toPx()))
                            drawRoundRect(plateColor(w), Offset(right + gap, cy - h / 2), Size(pw, h), CornerRadius(3.dp.toPx()))
                            right += pw + gap
                        }
                    }
                }
            }
        }
        item {
            AppCard {
                MutedText("Per sisi, batang ${Logic.kg(bar)} kg")
                if (plates.isEmpty()) {
                    Text(if (target <= bar) "Batang saja" else "Tidak ada piringan", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(plates.joinToString(" + ") { "${it.second} × ${Logic.kg(it.first)} kg" }, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                if (leftover > 0.0) MutedText("Sisa ${Logic.kg(leftover)} kg per sisi tidak bisa dipenuhi piringan standar.")
                else MutedText("Total ${Logic.kg(target)} kg")
            }
        }
        item { MutedText("Preset cepat") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(40.0, 60.0, 80.0, 100.0)) { v -> AppChip("${Logic.kg(v)} kg", target == v) { target = v } }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
