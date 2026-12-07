package com.zenn889.putar.ui

import com.zenn889.putar.ui.theme.LocalLiquidGlass
import com.zenn889.putar.ui.theme.glassReflection
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.zenn889.putar.data.Track
import com.zenn889.putar.data.toArtUri
import com.zenn889.putar.ui.theme.Coral
import com.zenn889.putar.ui.theme.FaintInk
import com.zenn889.putar.ui.theme.Ink
import com.zenn889.putar.ui.theme.MutedInk
import com.zenn889.putar.ui.theme.Elev
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.ui.theme.rememberIsLowRamDevice

/** Wadah progres yang berdetak — hanya konsumennya (mini & layar penuh)
 *  yang ikut recompose, bukan seluruh pohon UI. */
class ProgressState {
    val positionMs = mutableLongStateOf(0L)
}

/** Cermin kondisi pemutar untuk UI. */
data class PlayerMirror(
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val artwork: Uri? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playing: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Int = androidx.media3.common.Player.REPEAT_MODE_OFF,
    val hasMedia: Boolean = false,
    val index: Int = -1,
    val speed: Float = 1f
)

fun fmtMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s)
    else "%d:%02d".format(m, s)
}

private val sleeveColors = listOf(
    Color(0xFF973D46), Color(0xFF494776), Color(0xFF146863),
    Color(0xFF814821), Color(0xFF2F5784), Color(0xFF754069)
)

@Composable
fun ArtPlaceholder(modifier: Modifier = Modifier, seed: String? = null) {
    val initial = seed?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
    val tone = sleeveColors[Math.floorMod(seed.hashCode(), sleeveColors.size)]
    Box(
        modifier = modifier.clearAndSetSemantics {}.drawWithCache {
            val edge = size.minDimension
            val spindle = Offset(size.width * 0.83f, size.height * 0.70f)
            val background = Brush.linearGradient(listOf(tone, Color(0xFF171521)))
            val groove = Stroke(width = (edge * 0.007f).coerceAtLeast(1f))
            onDrawBehind {
                drawRect(background)
                drawCircle(Color.Black.copy(alpha = 0.24f), edge * 0.72f, spindle)
                for (ring in 1..5) {
                    drawCircle(Color.White.copy(alpha = 0.14f), edge * (0.18f + ring * 0.09f), spindle, style = groove)
                }
                drawCircle(tone, edge * 0.14f, spindle)
                drawCircle(Color.White.copy(alpha = 0.70f), edge * 0.025f, spindle)
            }
        },
        contentAlignment = Alignment.TopStart
    ) {
        if (initial != null) {
            Text(initial, modifier = Modifier.padding(start = Space.sm, top = Space.xs),
                color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.MusicNote, null, Modifier.padding(Space.sm).size(22.dp), tint = Color.White)
        }
    }
}

@Composable
fun AlbumArt(
    uri: Uri?,
    size: Dp = Dp.Unspecified,
    shape: Shape = RoundedCornerShape(Radius.sm),
    modifier: Modifier = Modifier,
    /** Dipakai hanya saat gambarnya tidak ada: huruf awal judul sebagai penanda. */
    seed: String? = null
) {
    val artMod = modifier.size(size).clip(shape)
    if (uri == null) {
        ArtPlaceholder(artMod, seed)
        return
    }
    SubcomposeAsyncImage(
        model = uri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = artMod
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
            else -> ArtPlaceholder(Modifier.fillMaxSize(), seed)
        }
    }
}

/** Tiga batang EQ kecil yang beranimasi — penanda lagu sedang diputar. */
@Composable
private fun MiniEq() {
    if (rememberIsLowRamDevice()) {
        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = Coral,
            modifier = Modifier.padding(end = 8.dp).size(13.dp))
        return
    }
    val t = rememberInfiniteTransition(label = "eq-mini")
    val h1 = t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "a")
    val h2 = t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(560), RepeatMode.Reverse), label = "b")
    val h3 = t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "c")
    Row(
        modifier = Modifier.padding(end = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(h1.value, h2.value, h3.value).forEach { v ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(6.dp + 8.dp * v)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Coral)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onSwipeLeft: (() -> Unit)? = null,
    onSwipeRight: (() -> Unit)? = null
) {
    // U5: getaran halus pada tekan lama & geser — dulu semuanya bisu
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.sm, vertical = 1.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(
                if (isCurrent) Coral.copy(alpha = 0.16f) else Color.Transparent
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick?.let { asli ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        asli()
                    }
                }
            )
            .pointerInput(onSwipeLeft, onSwipeRight) {
                var acc = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, d -> acc += d },
                    onDragEnd = {
                        if (acc <= -110f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeLeft?.invoke()
                        } else if (acc >= 110f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeRight?.invoke()
                        }
                        acc = 0f
                    },
                    onDragCancel = { acc = 0f }
                )
            }
            .padding(horizontal = Space.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            track.artUri.toArtUri(),
            size = 52.dp,
            shape = RoundedCornerShape(Radius.sm),
            seed = track.title
        )
        Spacer(Modifier.width(Space.lg))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isCurrent) Coral else Ink
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = track.displayArtist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        if (isCurrent) {
            MiniEq()
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = fmtMs(track.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = FaintInk
        )
    }
}

@Composable
fun MiniPlayer(
    mirror: PlayerMirror,
    progress: ProgressState,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    if (!mirror.hasMedia) return
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val tint = rememberArtColor(mirror.artwork) ?: colors.primary
    val (deep, bright) = remember(tint) { tonalPair(tint) }
    val accent = if (dark) bright else deep

    Surface(
        color = colors.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f)),
        shadowElevation = Elev.card,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.sm)
            .padding(bottom = Space.xs)
    ) {
        Column(
            Modifier.glassReflection(LocalLiquidGlass.current).background(
                Brush.horizontalGradient(
                    listOf(accent.copy(alpha = if (dark) 0.25f else 0.12f), Color.Transparent)
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onClick) {
                        var acc = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, d -> acc += d },
                            onDragEnd = { if (acc <= -90f) onClick() }
                        )
                    }
                    .clickable(role = Role.Button, onClickLabel = "Buka pemutar", onClick = onClick)
                    .padding(start = Space.sm, end = Space.xs, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(
                    mirror.artwork,
                    size = 44.dp,
                    seed = mirror.title
                )
                Spacer(Modifier.width(Space.sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = mirror.title.ifBlank { "PureWave" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        text = mirror.artist.ifBlank { "Artis tak dikenal" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                FilledIconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (mirror.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (mirror.playing) "Jeda" else "Putar",
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = colors.onSurface
                    )
                }
            }
            if (mirror.durationMs > 0L) {
                val fraction = { (progress.positionMs.longValue.toFloat() / mirror.durationMs).coerceIn(0f, 1f) }
                Box(
                    Modifier
                        .padding(horizontal = Space.md)
                        .padding(bottom = Space.xs)
                        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction(), 0f..1f) }
                ) {
                    WaveSeekTrack(
                        progress = fraction,
                        playing = mirror.playing,
                        active = accent,
                        inactive = colors.onSurface.copy(alpha = 0.14f),
                        height = 8.dp
                    )
                }
            }
        }
    }
}

@Composable
fun CenteredLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Coral)
    }
}

@Composable
fun LibraryList(
    tracks: List<Track>,
    currentMediaId: String?,
    onPlay: (index: Int) -> Unit,
    onLongClickTrack: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp
        )
    ) {
        if (header != null) item(contentType = "header") { header() }
        itemsIndexed(tracks, key = { _, t -> t.contentUri }) { index, track ->
            TrackRow(
                track = track,
                isCurrent = track.contentUri == currentMediaId,
                onClick = { onPlay(index) },
                onLongClick = onLongClickTrack?.let { { it(track) } }
            )
        }
    }
}

