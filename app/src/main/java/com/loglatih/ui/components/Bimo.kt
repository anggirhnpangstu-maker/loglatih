package com.loglatih.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.loglatih.ui.theme.Amber
import com.loglatih.ui.theme.Ink
import com.loglatih.ui.theme.Lime

enum class BimoPose { WAVE, LIFT, CLIP, PLATE, THUMB, READ, WRENCH }

private fun DrawScope.ln(k: Float, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 5f) =
    drawLine(Ink, Offset(x1 * k, y1 * k), Offset(x2 * k, y2 * k), strokeWidth = w * k, cap = StrokeCap.Round)

private fun DrawScope.disc(k: Float, cx: Float, cy: Float, r: Float, fill: Color, outline: Boolean = true, w: Float = 3f) {
    drawCircle(fill, r * k, Offset(cx * k, cy * k))
    if (outline) drawCircle(Ink, r * k, Offset(cx * k, cy * k), style = Stroke(w * k))
}

private fun DrawScope.eyes(k: Float) {
    drawCircle(Ink, 3.5f * k, Offset(41 * k, 52 * k))
    drawCircle(Ink, 3.5f * k, Offset(59 * k, 52 * k))
}

private fun DrawScope.smile(k: Float) {
    val p = Path().apply {
        moveTo(40 * k, 64 * k)
        quadraticBezierTo(50 * k, 74 * k, 60 * k, 64 * k)
    }
    drawPath(p, Ink, style = Stroke(3f * k, cap = StrokeCap.Round))
}

/** Maskot Bimo, digambar dengan Canvas. Tiap layar memakai pose berbeda dan sedikit bergerak naik turun. */
@Composable
fun Bimo(pose: BimoPose, size: Dp = 72.dp, modifier: Modifier = Modifier, level: Int = 1) {
    val transition = rememberInfiniteTransition(label = "bimo")
    val dy by transition.animateFloat(
        initialValue = 0f, targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy"
    )
    Canvas(modifier.size(size).graphicsLayer { translationY = dy * density }) {
        val k = this.size.width / 100f
        // badan dan kaki
        disc(k, 50f, 58f, 28f, Lime)
        drawOval(Ink, Offset(31 * k, 87 * k), Size(18 * k, 8 * k))
        drawOval(Ink, Offset(51 * k, 87 * k), Size(18 * k, 8 * k))
        when (pose) {
            BimoPose.WAVE -> {
                ln(k, 24f, 64f, 12f, 80f); ln(k, 76f, 60f, 90f, 34f)
                disc(k, 90f, 31f, 6f, Lime, w = 2.5f); eyes(k); smile(k)
            }
            BimoPose.LIFT -> {
                ln(k, 26f, 58f, 14f, 30f); ln(k, 74f, 58f, 86f, 30f); ln(k, 4f, 28f, 96f, 28f, 4f)
                for (x in listOf(3f, 89f)) {
                    drawRoundRect(Amber, Offset(x * k, 15 * k), Size(8 * k, 26 * k), CornerRadius(2 * k))
                    drawRoundRect(Ink, Offset(x * k, 15 * k), Size(8 * k, 26 * k), CornerRadius(2 * k), style = Stroke(2.5f * k))
                }
                eyes(k); ln(k, 36f, 44f, 46f, 47f, 2.5f); ln(k, 64f, 44f, 54f, 47f, 2.5f); ln(k, 42f, 68f, 58f, 68f, 3f)
            }
            BimoPose.CLIP -> {
                ln(k, 24f, 66f, 16f, 68f); ln(k, 76f, 60f, 95f, 46f)
                drawRoundRect(Color.White, Offset(2 * k, 56 * k), Size(24 * k, 32 * k), CornerRadius(3 * k))
                drawRoundRect(Ink, Offset(2 * k, 56 * k), Size(24 * k, 32 * k), CornerRadius(3 * k), style = Stroke(2.5f * k))
                ln(k, 7f, 66f, 21f, 66f, 2f); ln(k, 7f, 74f, 21f, 74f, 2f); ln(k, 7f, 82f, 16f, 82f, 2f)
                eyes(k); smile(k)
            }
            BimoPose.PLATE -> {
                ln(k, 26f, 64f, 38f, 80f); ln(k, 74f, 64f, 62f, 80f); eyes(k); smile(k)
                disc(k, 50f, 84f, 14f, Amber); disc(k, 50f, 84f, 4f, Color.White, w = 2f)
            }
            BimoPose.THUMB -> {
                ln(k, 24f, 64f, 12f, 80f); ln(k, 76f, 62f, 90f, 42f)
                disc(k, 90f, 38f, 6f, Lime, w = 2.5f); ln(k, 90f, 32f, 90f, 24f, 4f)
                val star = Path().apply {
                    val pts = listOf(20f to 14f, 23f to 22f, 31f to 22f, 25f to 27f, 27f to 35f, 20f to 30f, 13f to 35f, 15f to 27f, 9f to 22f, 17f to 22f)
                    moveTo(pts[0].first * k, pts[0].second * k)
                    pts.drop(1).forEach { lineTo(it.first * k, it.second * k) }
                    close()
                }
                drawPath(star, Amber); drawPath(star, Ink, style = Stroke(2f * k))
                eyes(k)
                val grin = Path().apply {
                    moveTo(38 * k, 62 * k); quadraticBezierTo(50 * k, 78 * k, 62 * k, 62 * k); close()
                }
                drawPath(grin, Color.White); drawPath(grin, Ink, style = Stroke(2.5f * k))
            }
            BimoPose.READ -> {
                ln(k, 26f, 64f, 30f, 74f); ln(k, 74f, 64f, 70f, 74f)
                drawCircle(Ink, 8 * k, Offset(41 * k, 52 * k), style = Stroke(2.5f * k))
                drawCircle(Ink, 8 * k, Offset(59 * k, 52 * k), style = Stroke(2.5f * k))
                ln(k, 49f, 52f, 51f, 52f, 2.5f)
                drawCircle(Ink, 2.5f * k, Offset(41 * k, 52 * k)); drawCircle(Ink, 2.5f * k, Offset(59 * k, 52 * k))
                val s = Path().apply { moveTo(43 * k, 65 * k); quadraticBezierTo(50 * k, 70 * k, 57 * k, 65 * k) }
                drawPath(s, Ink, style = Stroke(2.5f * k, cap = StrokeCap.Round))
                drawRoundRect(Color.White, Offset(28 * k, 72 * k), Size(44 * k, 20 * k), CornerRadius(3 * k))
                drawRoundRect(Ink, Offset(28 * k, 72 * k), Size(44 * k, 20 * k), CornerRadius(3 * k), style = Stroke(2.5f * k))
                ln(k, 50f, 72f, 50f, 92f, 2f)
            }
            BimoPose.WRENCH -> {
                ln(k, 24f, 64f, 12f, 80f); ln(k, 76f, 62f, 90f, 42f)
                drawCircle(Ink, 6 * k, Offset(90 * k, 37 * k), style = Stroke(3f * k))
                eyes(k); smile(k)
                drawArc(Amber, 180f, 180f, true, Offset(22 * k, 18 * k), Size(56 * k, 56 * k))
                drawArc(Ink, 180f, 180f, true, Offset(22 * k, 18 * k), Size(56 * k, 56 * k), style = Stroke(3f * k))
                ln(k, 17f, 46f, 83f, 46f, 4f)
            }
        }
        // Aksesori naik seiring level: ikat kepala (level 3) dan bintang emas di atas kepala (level 5).
        if (level >= 3) {
            val red = Color(0xFFE24B4A)
            drawLine(red, Offset(26 * k, 41 * k), Offset(74 * k, 41 * k), strokeWidth = 5f * k, cap = StrokeCap.Round)
            drawLine(red, Offset(74 * k, 41 * k), Offset(84 * k, 47 * k), strokeWidth = 3f * k, cap = StrokeCap.Round)
        }
        if (level >= 5) {
            val star = Path().apply {
                val pts = listOf(50f to 8f, 53f to 16f, 61f to 16f, 55f to 21f, 57f to 29f, 50f to 24f, 43f to 29f, 45f to 21f, 39f to 16f, 47f to 16f)
                moveTo(pts[0].first * k, pts[0].second * k)
                pts.drop(1).forEach { lineTo(it.first * k, it.second * k) }
                close()
            }
            drawPath(star, Amber)
            drawPath(star, Ink, style = Stroke(2f * k))
        }
    }
}
