package com.zenn889.putar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.data.Album
import com.zenn889.putar.data.FolderItem
import com.zenn889.putar.data.Track
import com.zenn889.putar.data.toArtUri
import com.zenn889.putar.ui.theme.Coral
import com.zenn889.putar.ui.theme.Elev
import com.zenn889.putar.ui.theme.Ink
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.ui.theme.FaintInk
import com.zenn889.putar.ui.theme.MutedInk
import com.zenn889.putar.ui.theme.SurfaceHigh

enum class LibraryTab(val label: String) {
    LAGU("Lagu"),
    ALBUM("Album"),
    ARTIS("Artis"),
    FOLDER("Folder"),
    VIDEO("Video"),
    FAVORIT("Favorit")
}

/* ---------- util pengelompokan ---------- */

fun buildArtistItems(tracks: List<Track>): List<Pair<String, Int>> =
    tracks.groupingBy { it.displayArtist }
        .eachCount()
        .toList()
        .sortedBy { it.first.lowercase() }

fun buildFolderItems(tracks: List<Track>): List<FolderItem> =
    tracks.groupingBy { it.folder.orEmpty() }
        .eachCount()
        .map { (key, count) ->
            val name = if (key.isEmpty()) "Lainnya"
            else key.trim('/').substringAfterLast('/')
            FolderItem(key = key, name = name, path = key, songCount = count)
        }
        .sortedBy { it.name.lowercase() }

/* ---------- baris Album / Artis / Folder ---------- */

@Composable
fun AlbumCard(album: Album, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.lg),
        color = colors.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.38f))
    ) {
        Column(Modifier.padding(Space.sm)) {
            AlbumArt(
                uri = album.artUri.toArtUri(),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = RoundedCornerShape(Radius.md),
                seed = album.title
            )
            Spacer(Modifier.height(Space.sm))
            Text(
                album.title,
                modifier = Modifier.padding(horizontal = Space.xs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                "${album.displayArtist} · ${album.songCount} lagu",
                modifier = Modifier.padding(horizontal = Space.xs).padding(bottom = Space.xs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AlbumDetails(album: Album, tracks: List<Track>, onPlay: () -> Unit, onShuffle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val duration = remember(tracks) { tracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
    val metadata = if (duration > 0L) "${tracks.size} lagu · ${fmtMs(duration)}" else "${tracks.size} lagu"
    val shape = RoundedCornerShape(Radius.xl)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.sm),
        shape = shape,
        color = colors.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(colors.primary.copy(alpha = 0.19f), Color.Transparent)
                    )
                )
                .padding(Space.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val artShape = RoundedCornerShape(Radius.lg)
            AlbumArt(
                uri = album.artUri.toArtUri(),
                size = 148.dp,
                shape = artShape,
                modifier = Modifier.shadow(Elev.card, artShape),
                seed = album.title
            )
            Spacer(Modifier.height(Space.md))
            Text(
                album.title,
                modifier = Modifier.semantics { heading() },
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Text(
                album.displayArtist,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                metadata,
                modifier = Modifier.padding(top = Space.xs),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Space.md),
                horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onPlay, enabled = tracks.isNotEmpty()) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.xs))
                    Text("Putar")
                }
                OutlinedButton(onClick = onShuffle, enabled = tracks.isNotEmpty()) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.xs))
                    Text("Acak")
                }
            }
        }
    }
}

@Composable
fun ArtistRow(name: String, songCount: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Space.md, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFFF744A), Color(0xFFB22C12)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initials(name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF8F2)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Ink
            )
            Text(
                if (songCount == 1) "1 lagu" else "$songCount lagu",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
    }
}

@Composable
fun FolderRow(item: FolderItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Space.md, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Radius.sm))
                .background(SurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Folder,
                contentDescription = null,
                tint = Coral,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Ink
            )
            Text(
                item.path.ifBlank { "Penyimpanan utama" } + " · ${item.songCount} lagu",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
    }
}

@Composable
fun BackBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SimpleEmpty(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = FaintInk,
            textAlign = TextAlign.Center)
    }
}

private fun initials(name: String): String {
    val words = name.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].first().toString() + words[1].first()).uppercase()
    }
}

/** Label untuk album yang pemiliknya berbeda-beda (kompilasi). */
internal const val VARIOUS_ARTISTS = "Berbagai artis"

internal fun buildAlbumsFrom(tracks: List<Track>): List<Album> =
    tracks.filter { it.albumId != null }
        .groupBy { it.albumId!! }
        .map { (_, list) ->
            Album(
                albumId = list.first().albumId!!,
                title = list.first().albumTitle ?: "Tanpa album",
                artist = albumArtistOf(list),
                songCount = list.size,
                folder = list.firstNotNullOfOrNull { it.folder },
                artUri = list.firstNotNullOfOrNull { it.artUri }
            )
        }
        .sortedBy { it.title.lowercase() }

/**
 * Pemilik album. Diutamakan tag `ALBUM_ARTIST` (pemilik album yang sebenarnya);
 * kalau tidak ada, diambil dari artis lagu-lagunya. Begitu lagu-lagunya punya
 * pemilik berbeda-beda (kompilasi), dipakai label netral "Berbagai artis" —
 * sebelumnya album seperti itu dinamai dari lagu pertamanya saja, sehingga
 * kompilasi tampak seperti album milik satu artis.
 */
internal fun albumArtistOf(list: List<Track>): String {
    val fromTag = list.mapNotNull { it.albumArtist?.takeIf { a -> a.isNotBlank() } }.distinct()
    if (fromTag.size == 1) return fromTag.first()
    if (fromTag.size > 1) return VARIOUS_ARTISTS
    val performers = list.map { it.artist }.filter { it.isNotBlank() }.distinct()
    return when {
        performers.size == 1 -> performers.first()
        performers.isEmpty() -> ""
        else -> VARIOUS_ARTISTS
    }
}
