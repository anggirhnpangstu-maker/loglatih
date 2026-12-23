package com.loglatih.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loglatih.ui.theme.RingGreen
import java.util.Locale

/** Efek tekan: mengecil sedikit dengan animasi pegas, plus getar ringan saat diklik. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = 600f), label = "press")
    val haptic = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun ScreenHeader(sub: String, title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        trailing?.invoke()
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    outline: Color? = null,
    container: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick) else Modifier)
            .clip(shape)
            .background(container)
            .then(if (outline != null) Modifier.border(2.dp, outline, shape) else Modifier)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun AppButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .then(if (enabled) Modifier.pressable(onClick) else Modifier)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (filled) cs.primary else cs.surfaceVariant)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (filled) cs.onPrimary else cs.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun AppChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .pressable(onClick)
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) cs.primary else cs.surfaceVariant)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) cs.onPrimary else cs.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** Tombol bulat kecil untuk + dan − . */
@Composable
fun RoundButton(text: String, onClick: () -> Unit, filled: Boolean = false, size: Dp = 44.dp) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).pressable(onClick).clip(CircleShape).background(if (filled) cs.primary else cs.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (filled) cs.onPrimary else cs.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

/** Cincin progres yang terisi bertahap saat tampil. */
@Composable
fun ProgressRing(progress: Float, label: String, modifier: Modifier = Modifier, size: Dp = 84.dp, color: Color = RingGreen) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "ring")
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width * 0.1f
            val arcSize = Size(this.size.width - w, this.size.height - w)
            val topLeft = Offset(w / 2, w / 2)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            drawArc(color, -90f, 360f * anim, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(label, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

/** Angka yang berubah dengan animasi hitung naik, dengan pemisah ribuan. */
@Composable
fun AnimatedCount(value: Double, suffix: String, fontSize: Int = 24) {
    val v by animateFloatAsState(value.toFloat(), tween(800), label = "count")
    Text(
        String.format(Locale("id", "ID"), "%,.0f", v.toDouble()) + suffix,
        fontSize = fontSize.sp, fontWeight = FontWeight.Bold
    )
}

@Composable
fun TipBanner(pose: BimoPose, message: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.primaryContainer).padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Bimo(pose, 68.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Bimo", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = cs.onPrimaryContainer)
            Text(message, fontSize = 13.sp, color = cs.onPrimaryContainer)
        }
    }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, fontSize: Int = 12) =
    Text(text, modifier, fontSize = fontSize.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Banner rekor baru: muncul membesar dengan animasi pegas, ditemani Bimo. */
@Composable
fun RecordBanner(message: String) {
    var shown by remember(message) { mutableStateOf(false) }
    LaunchedEffect(message) { shown = true }
    AnimatedVisibility(visible = shown, enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.8f, animationSpec = spring())) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(com.loglatih.ui.theme.LimeSoft).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Bimo(BimoPose.THUMB, 56.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Rekor baru!", color = com.loglatih.ui.theme.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(message, color = com.loglatih.ui.theme.Ink, fontSize = 13.sp)
            }
        }
    }
}
