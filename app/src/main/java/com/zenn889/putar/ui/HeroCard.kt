package com.zenn889.putar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zenn889.putar.data.Track
import com.zenn889.putar.data.toArtUri
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space

private fun fmtDurLabel(msTotal: Long): String {
    val totalMin = msTotal / 60_000L
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0L && m > 0L -> "$h jam $m mnt"
        h > 0L -> "$h jam"
        m > 0L -> "$m mnt"
        else -> "<1 mnt"
    }
}

private fun fmtCount(n: Int): String =
    n.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
fun HeroCard(songs: List<Track>, title: String = "Pustaka kamu", onShuffleAll: () -> Unit) {
    val totalMs = remember(songs) { songs.sumOf { it.durationMs.coerceAtLeast(0L) } }
    val albums = remember(songs) { songs.mapNotNull { it.albumId }.toSet().size }
    val artwork = remember(songs) { songs.firstNotNullOfOrNull { it.artUri.toArtUri() } }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val base = colors.primary.copy(alpha = 0.22f).compositeOver(Color(0xFF131218))
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Surface(
        onClick = onShuffleAll,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.sm),
        shape = RoundedCornerShape(Radius.xl),
        color = base,
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Box {
            Box(Modifier.matchParentSize()) {
                if (artwork != null) {
                    AsyncImage(
                        model = artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.70f)
                    )
                } else {
                    Icon(
                        Icons.Filled.Album,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = Space.lg).size(132.dp)
                    )
                }
                val scrim = Brush.horizontalGradient(
                    0f to if (rtl) base.copy(alpha = 0.18f) else base,
                    0.45f to base.copy(alpha = 0.83f),
                    1f to if (rtl) base else base.copy(alpha = 0.18f)
                )
                Box(Modifier.matchParentSize().background(scrim))
                Box(Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(base.copy(alpha = 0.22f), Color.Transparent, base.copy(alpha = 0.70f)))
                ))
            }
            Column(
                Modifier.fillMaxWidth().heightIn(min = 186.dp).padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.md, Alignment.CenterVertically)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(title, style = typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${fmtCount(songs.size)} lagu · $albums album · ${fmtDurLabel(totalMs)}",
                        style = typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = Color.White,
                    contentColor = Color(0xFF211923)
                ) {
                    Row(
                        Modifier.padding(horizontal = Space.lg, vertical = Space.md),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Acak semua", style = typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
