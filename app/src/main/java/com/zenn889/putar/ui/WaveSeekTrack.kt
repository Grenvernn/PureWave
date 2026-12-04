package com.zenn889.putar.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Bentuk gelombang disimpan sampai ukuran berubah; posisi putar hanya mengubah potongan warnanya. */
@Composable
internal fun WaveSeekTrack(progress: () -> Float, active: Color, inactive: Color, height: Dp = 14.dp) {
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
                moveTo(inset, center)
                repeat(cycles) { i ->
                    val x = inset + i * period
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
                drawPath(wave, inactive, style = stroke)
                val fraction = progress().coerceIn(0f, 1f)
                if (fraction > 0f) {
                    val played = size.width * fraction
                    clipRect(left = if (rtl) size.width - played else 0f, right = if (rtl) size.width else played) {
                        drawPath(wave, active, style = stroke)
                    }
                }
            }
        }
    )
}
