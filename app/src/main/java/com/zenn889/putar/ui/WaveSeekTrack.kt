package com.zenn889.putar.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import com.zenn889.putar.ui.theme.rememberIsLowRamDevice
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Bentuk gelombang disimpan sampai ukuran berubah; posisi putar hanya mengubah potongan warnanya. */
@Composable
internal fun WaveSeekTrack(progress: () -> Float, active: Color, inactive: Color, height: Dp = 14.dp, playing: Boolean = false) {
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val phase = if (playing && !rememberIsLowRamDevice() && motion?.scaleFactor != 0f) {
        rememberInfiniteTransition(label = "Gelombang musik").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
            label = "Fase gelombang"
        )
    } else null
    Box(
        Modifier.fillMaxWidth().height(height).drawWithCache {
            val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2f
            val width = (size.width - stroke.width).coerceAtLeast(0f)
            val center = size.height / 2f
            val amplitude = minOf(4.25.dp.toPx(), (center - inset).coerceAtLeast(0f))
            val cycles = (width / 25.dp.toPx()).roundToInt().coerceAtLeast(1)
            val period = width / cycles
            val rtl = layoutDirection == LayoutDirection.Rtl
            val wave = Path().apply {
                moveTo(inset - period, center)
                repeat(cycles + 2) { i ->
                    val x = inset + (i - 1) * period
                    cubicTo(
                        x + period * 0.18f, center - amplitude,
                        x + period * 0.32f, center - amplitude,
                        x + period * 0.5f, center
                    )
                    cubicTo(
                        x + period * 0.68f, center + amplitude,
                        x + period * 0.82f, center + amplitude,
                        x + period, center
                    )
                }
            }

            onDrawBehind {
                val played = size.width * progress().coerceIn(0f, 1f)
                val boundary = if (rtl) size.width - played else played
                clipRect(left = if (rtl) 0f else boundary, right = if (rtl) boundary else size.width) {
                    drawPath(wave, inactive, style = stroke)
                }
                if (played > 0f) {
                    clipRect(left = if (rtl) boundary else 0f, right = if (rtl) size.width else boundary) {
                        val offset = (phase?.value ?: 0f) * period
                        translate(left = if (rtl) -offset else offset) {
                            drawPath(wave, active, style = stroke)
                        }
                    }
                }
            }
        }
    )
}
