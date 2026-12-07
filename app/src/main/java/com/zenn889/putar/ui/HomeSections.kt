package com.zenn889.putar.ui

import com.zenn889.putar.ui.theme.LocalLiquidGlass
import com.zenn889.putar.ui.theme.glassReflection
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.data.Album
import com.zenn889.putar.data.Track
import com.zenn889.putar.data.toArtUri
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space

@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.lg).padding(top = Space.md, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        if (onAction != null && actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        } else if (count != null) {
            Text(count.toString(), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun ContinueRow(mirror: PlayerMirror, progress: ProgressState, track: Track?, onToggle: () -> Unit) {
    val title = mirror.title.ifBlank { track?.title ?: "Tanpa judul" }
    val artist = mirror.artist.ifBlank { track?.displayArtist ?: "Artis tak dikenal" }
    val duration = mirror.durationMs.takeIf { it > 0 } ?: track?.durationMs ?: 0L
    val fraction = { if (duration > 0) (progress.positionMs.longValue.toFloat() / duration).coerceIn(0f, 1f) else 0f }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.xs),
        shape = RoundedCornerShape(Radius.lg),
        color = colors.primary.copy(alpha = 0.08f).compositeOver(colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(Modifier.glassReflection(LocalLiquidGlass.current).padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(if (mirror.playing) "Sedang diputar" else "Lanjutkan mendengarkan", style = typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(mirror.artwork ?: track?.artUri.toArtUri(), size = 52.dp, seed = title)
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        "$artist · ${fmtMs(progress.positionMs.longValue)}",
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
                    Icon(if (mirror.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (mirror.playing) "Jeda" else "Putar", tint = colors.onPrimary)
                }
            }
            if (duration > 0L) {
                Box(Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction(), 0f..1f) }) {
                    WaveSeekTrack(
                        progress = fraction,
                        playing = mirror.playing,
                        active = colors.primary,
                        inactive = colors.onSurface.copy(alpha = 0.16f),
                        height = 8.dp
                    )
                }
            }
        }
    }
}

/** Recent plays keep their playback order even when only the first tiles are visible. */
@Composable
fun RecentPlays(tracks: List<Track>, onPlay: (List<Track>, Int) -> Unit) {
    if (tracks.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 640.dp && LocalDensity.current.fontScale <= 1.3f -> 3
            maxWidth >= 340.dp && LocalDensity.current.fontScale <= 1.3f -> 2
            else -> 1
        }
        val previewCount = columns * 2
        val hasMore = tracks.size > previewCount
        val visible = if (expanded) tracks.size else minOf(previewCount, tracks.size)
        Column {
            SectionHeader(
                title = "Putar lagi",
                actionLabel = if (expanded) "Ringkas" else "Lihat semua",
                onAction = if (hasMore) ({ expanded = !expanded }) else null
            )
            Column(
                Modifier.padding(horizontal = Space.lg),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                for (start in 0 until visible step columns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        repeat(columns) { offset ->
                            val index = start + offset
                            if (index >= visible) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val track = tracks[index]
                                Surface(
                                    onClick = { onPlay(tracks, index) },
                                    modifier = Modifier.weight(1f),
                                    color = colors.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(Radius.sm)
                                ) {
                                    Row(
                                        Modifier.heightIn(min = 56.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                                    ) {
                                        AlbumArt(track.artUri.toArtUri(), size = 52.dp,
                                            shape = RoundedCornerShape(Radius.xs), seed = track.title)
                                        Column(Modifier.weight(1f).padding(end = Space.sm, top = Space.xs, bottom = Space.xs)) {
                                            Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text(track.displayArtist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverTile(title: String, subtitle: String, artwork: String?, action: String, onClick: () -> Unit) {
    Column(
        Modifier.width(148.dp).clip(RoundedCornerShape(Radius.sm))
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
    ) {
        AlbumArt(artwork.toArtUri(), size = 148.dp, shape = RoundedCornerShape(Radius.sm), seed = title)
        Spacer(Modifier.height(Space.sm))
        Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TrackStrip(title: String, tracks: List<Track>, onPlay: (List<Track>, Int) -> Unit) {
    if (tracks.isEmpty()) return
    Column {
        SectionHeader(title)
        LazyRow(contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            itemsIndexed(tracks, key = { _, track -> track.contentUri }) { index, track ->
                CoverTile(track.title, track.displayArtist, track.artUri, "Putar lagu") { onPlay(tracks, index) }
            }
        }
    }
}

/** Keep the newest track from each album and each ungrouped track in its own right. */
internal fun recentlyAddedPicks(songs: List<Track>): List<Track> {
    val seenAlbums = HashSet<Long>()
    return songs.sortedByDescending { it.dateAddedMs }.asSequence().filter { track ->
        val albumId = track.albumId
        albumId == null || albumId == 0L || seenAlbums.add(albumId)
    }.take(12).toList()
}

@Composable
fun RecentlyAddedRow(
    songs: List<Track>,
    albums: List<Album>,
    onAlbum: (Album) -> Unit,
    onPlay: (List<Track>, Int) -> Unit
) {
    val picks = remember(songs) { recentlyAddedPicks(songs) }
    val byId = remember(albums) { albums.associateBy { it.albumId } }
    if (picks.isEmpty()) return
    Column {
        SectionHeader("Baru ditambahkan")
        LazyRow(contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            itemsIndexed(picks, key = { _, track -> track.contentUri }) { index, track ->
                val album = track.albumId?.takeIf { it != 0L }?.let(byId::get)
                if (album != null) {
                    CoverTile(album.title, "Album · ${album.displayArtist}", album.artUri, "Buka album") { onAlbum(album) }
                } else {
                    CoverTile(track.title, "Lagu · ${track.displayArtist}", track.artUri, "Putar lagu") { onPlay(picks, index) }
                }
            }
        }
    }
}

data class QuickEntry(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
    val accent: Boolean = false
)

@Composable
fun QuickAccessRow(entries: List<QuickEntry>, onSelect: (QuickEntry) -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        items(entries, key = { it.key }) { entry ->
            Surface(
                onClick = { onSelect(entry) },
                shape = CircleShape,
                color = if (entry.accent) colors.primaryContainer else colors.surfaceVariant,
                contentColor = if (entry.accent) colors.onPrimaryContainer else colors.onSurfaceVariant
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = Space.md),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(entry.icon, null, Modifier.size(18.dp))
                    Text(entry.label, style = MaterialTheme.typography.labelLarge)
                    entry.count?.let { Text(it.toString(), style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
}
