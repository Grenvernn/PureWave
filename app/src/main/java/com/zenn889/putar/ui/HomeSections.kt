package com.zenn889.putar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.data.Track
import com.zenn889.putar.data.toArtUri
import com.zenn889.putar.ui.theme.Coral
import com.zenn889.putar.ui.theme.FaintInk
import com.zenn889.putar.ui.theme.Ink
import com.zenn889.putar.ui.theme.MutedInk
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space

/**
 * Judul seksi beranda: batang aksen kecil + judul tebal + jumlah di kanan.
 * Dipakai semua bagian beranda supaya ritmenya konsisten.
 */
@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Coral)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
            ) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedInk,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/** Kartu "Lanjutkan" hanya muncul kalau posisi terakhir sudah lewat 5 detik. */
internal fun shouldOfferContinue(positionMs: Long): Boolean = positionMs > 5_000L

/**
 * Kartu "Lanjutkan mendengarkan" (U4) — lagu & posisi terakhir dari sesi
 * sebelumnya, supaya tidak perlu mencari lagunya lagi. Ketuk untuk melanjutkan;
 * pemutaran memakai jalur auto-resume yang sudah ada.
 */
@Composable
fun ContinueRow(track: Track, positionMs: Long, onPlay: () -> Unit) {
    val frac = if (track.durationMs > 0L) {
        (positionMs.toFloat() / track.durationMs).coerceIn(0f, 1f)
    } else 0f
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.xs),
        shape = RoundedCornerShape(Radius.lg),
        color = colors.primary.copy(alpha = 0.08f).compositeOver(colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text("Lanjutkan mendengarkan", style = typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(track.artUri.toArtUri(), size = 52.dp, seed = track.title)
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        "${track.displayArtist} · ${fmtMs(positionMs)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onPrimary)
                }
            }
            if (track.durationMs > 0L) {
                Box(Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(frac, 0f..1f) }) {
                    WaveSeekTrack(
                        progress = { frac },
                        active = colors.primary,
                        inactive = colors.onSurface.copy(alpha = 0.16f),
                        height = 8.dp
                    )
                }
            }
        }
    }
}

/** Strip horizontal kartu lagu ber-artwork album — dipakai beberapa bagian beranda. */
@Composable
fun TrackStrip(
    title: String,
    tracks: List<Track>,
    onPlay: (List<Track>, Int) -> Unit
) {
    if (tracks.isEmpty()) return
    Column {
        SectionHeader(title, tracks.size)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(tracks, key = { it.contentUri }) { track ->
                val idx = tracks.indexOf(track)
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .padding(end = 12.dp)
                        .clickable { onPlay(tracks, idx) }
                ) {
                    Box {
                        AlbumArt(
                            uri = track.artUri.toArtUri(),
                            size = 148.dp,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.shadow(14.dp, RoundedCornerShape(18.dp), clip = false),
                            seed = track.title
                        )
                        // tombol putar kecil menempel di sudut sampul
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(7.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = "Putar",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        track.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    Text(
                        track.displayArtist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

/**
 * Deret "Baru ditambahkan" ala beranda — satu kartu per album terbaru,
 * unik per album, maksimal 12.
 */
@Composable
fun RecentlyAddedRow(songs: List<Track>, onPlay: (List<Track>, Int) -> Unit) {
    val picks = remember(songs) {
        val seen = mutableSetOf<Long>()
        val out = ArrayList<Track>()
        for (t in songs.sortedByDescending { it.dateAddedMs }) {
            val a = t.albumId
            val key = if (a != null && a != 0L) a else (t.mediaId ?: -1L)
            if (seen.add(key)) out.add(t)
            if (out.size >= 12) break
        }
        out
    }
    if (picks.isEmpty()) return
    TrackStrip("Baru ditambahkan", picks, onPlay)
}

/** Satu petak pintasan di beranda. */
data class QuickEntry(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
    val accent: Boolean = false
)

@Composable
fun QuickAccessGrid(
    entries: List<QuickEntry>,
    onSelect: (QuickEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                pair.forEach { entry ->
                    Surface(
                        onClick = { onSelect(entry) },
                        shape = RoundedCornerShape(Radius.lg),
                        color = colors.surfaceVariant.copy(alpha = 0.40f),
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(Space.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(Radius.sm))
                                    .background(
                                        if (entry.accent) colors.primaryContainer else colors.surface
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    entry.icon,
                                    contentDescription = null,
                                    tint = if (entry.accent) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(Space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.label,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (entry.count != null) {
                                    Text(
                                        "${entry.count} item",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                // jaga lebar bila jumlah entri ganjil
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
