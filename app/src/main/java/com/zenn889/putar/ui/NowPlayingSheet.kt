package com.zenn889.putar.ui

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zenn889.putar.ui.theme.Elev
import com.zenn889.putar.ui.theme.Motion
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.ui.theme.rememberIsLowRamDevice
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingSheet(
    mirror: PlayerMirror,
    progress: ProgressState,
    controller: MediaController?,
    onDismiss: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenEqualizer: () -> Unit,
    sleepActive: Boolean,
    sleepLabel: String?,
    onSleep: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onSetSpeed: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val lowRam = rememberIsLowRamDevice()
    val tint = rememberArtColor(mirror.artwork) ?: colors.primary
    val (deep, bright) = remember(tint) { tonalPair(tint) }
    val accent = if (dark) bright else deep
    val glass = colors.onSurface.copy(alpha = if (dark) 0.11f else 0.07f)
    val glassBorder = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.15f))

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, sheetMaxWidth = 840.dp, containerColor = colors.surface, dragHandle = null) {
        BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight(0.96f)) {
            PlayerBackdrop(mirror.artwork, accent, dark, lowRam, Modifier.matchParentSize())
            val wide = maxWidth >= 560.dp && maxWidth > maxHeight
            val playSize = if (maxWidth < 320.dp || wide) 56.dp else 68.dp
            val utilityColumns = if (maxWidth < 342.dp || LocalDensity.current.fontScale > 1.25f || wide && maxWidth < 680.dp) 2 else 4
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = if (wide) 840.dp else 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = Space.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Tutup pemutar", tint = colors.onSurface)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Sedang diputar", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        sleepLabel?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = accent, textAlign = TextAlign.Center)
                        }
                    }
                    IconButton(onClick = onSleep) {
                        Icon(Icons.Filled.Timer, contentDescription = "Sleep timer",
                            tint = if (sleepActive) accent else colors.onSurfaceVariant)
                    }
                }

                PlayerBody(
                    wide = wide,
                    artwork = { artSize ->
                        val vinyl = rememberAppearance().vinyl
                        val artShape = if (vinyl) CircleShape else RoundedCornerShape(Radius.xl)
                        Crossfade(
                            targetState = mirror.artwork to mirror.title,
                            modifier = Modifier.size(artSize)
                                .shadow(Elev.card, artShape, clip = false)
                                .clip(artShape)
                                .border(glassBorder, artShape),
                            animationSpec = if (lowRam) snap() else tween(Motion.quick),
                            label = "sampul pemutar"
                        ) { (uri, title) ->
                            if (vinyl) {
                                VinylArt(uri, title, artSize, mirror.playing && !lowRam)
                            } else {
                                AlbumArt(uri = uri, size = artSize, shape = artShape, seed = title)
                            }
                        }
                    }
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Crossfade(
                            targetState = mirror.title to mirror.artist,
                            modifier = Modifier.weight(1f),
                            animationSpec = if (lowRam) snap() else tween(Motion.quick),
                            label = "judul lagu"
                        ) { (title, artist) ->
                            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                Text(
                                    title.ifBlank { "Belum ada lagu" }, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                                    color = colors.onSurface
                                )
                                Text(
                                    artist.ifBlank { "Artis tak dikenal" }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                                )
                            }
                        }
                        IconToggleButton(checked = isFavorite, onCheckedChange = { onToggleFavorite() }) {
                            Icon(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Favorit",
                                tint = if (isFavorite) accent else colors.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.lg),
                        color = glass,
                        border = glassBorder
                    ) {
                        Column(Modifier.padding(horizontal = Space.xs, vertical = Space.sm)) {
                            PlaybackSeekBar(mirror.durationMs, mirror.playing, progress, controller, accent)

                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconToggleButton(
                                    checked = mirror.shuffle,
                                    onCheckedChange = { onToggleShuffle() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Shuffle, contentDescription = "Acak",
                                        tint = if (mirror.shuffle) accent else colors.onSurfaceVariant)
                                }
                                IconButton(onClick = onPrev, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Lagu sebelumnya",
                                        tint = colors.onSurface, modifier = Modifier.size(32.dp))
                                }
                                Box(Modifier.weight(1.3f), contentAlignment = Alignment.Center) {
                                    FilledIconButton(
                                        onClick = onPlayPause,
                                        modifier = Modifier.size(playSize),
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = accent,
                                            contentColor = if (accent.luminance() >= 0.19f)
                                                Color(0xFF100E11) else Color.White
                                        )
                                    ) {
                                        Crossfade(
                                            targetState = mirror.playing,
                                            animationSpec = if (lowRam) snap() else tween(Motion.quick),
                                            label = "putar dan jeda"
                                        ) { playing ->
                                            Icon(
                                                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (playing) "Jeda" else "Putar",
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Lagu berikutnya",
                                        tint = colors.onSurface, modifier = Modifier.size(32.dp))
                                }
                                IconButton(onClick = onToggleRepeat, modifier = Modifier.weight(1f)) {
                                    val repeat = mirror.repeat
                                    Icon(
                                        if (repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                        contentDescription = when (repeat) {
                                            Player.REPEAT_MODE_ONE -> "Ulangi satu lagu"
                                            Player.REPEAT_MODE_ALL -> "Ulangi antrean"
                                            else -> "Ulangi nonaktif"
                                        },
                                        tint = if (repeat == Player.REPEAT_MODE_OFF) colors.onSurfaceVariant else accent
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        verticalArrangement = Arrangement.spacedBy(Space.sm),
                        maxItemsInEachRow = utilityColumns
                    ) {
                        Box(Modifier.weight(1f)) {
                            var showSpeed by remember { mutableStateOf(false) }
                            PlayerUtility(Icons.Filled.Speed, fmtSpeed(mirror.speed), "Kecepatan") {
                                showSpeed = true
                            }
                            DropdownMenu(expanded = showSpeed, onDismissRequest = { showSpeed = false }) {
                                SPEED_STEPS.forEach { speed ->
                                    DropdownMenuItem(
                                        text = { Text(fmtSpeed(speed)) },
                                        trailingIcon = {
                                            if (abs(speed - mirror.speed) < 0.01f) {
                                                Icon(Icons.Filled.Check, contentDescription = "Aktif")
                                            }
                                        },
                                        onClick = {
                                            showSpeed = false
                                            onSetSpeed(speed)
                                        }
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            PlayerUtility(Icons.Filled.Lyrics, "Lirik", onClick = onOpenLyrics)
                        }
                        Box(Modifier.weight(1f)) {
                            PlayerUtility(Icons.Filled.Equalizer, "Equalizer", onClick = onOpenEqualizer)
                        }
                        Box(Modifier.weight(1f)) {
                            PlayerUtility(Icons.AutoMirrored.Filled.QueueMusic, "Antrean", onClick = onOpenQueue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerBody(
    wide: Boolean,
    artwork: @Composable (Dp) -> Unit,
    controls: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight().padding(bottom = Space.sm)) {
        val scroll = rememberScrollState()
        if (wide) {
            val artSize = minOf(maxWidth * 0.38f, maxHeight - Space.md, 320.dp).coerceAtLeast(0.dp)
            Row(
                Modifier.fillMaxWidth().align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(Space.xl),
                verticalAlignment = Alignment.CenterVertically
            ) {
                artwork(artSize)
                Column(
                    Modifier.weight(1f).verticalScroll(scroll).padding(vertical = Space.sm),
                    verticalArrangement = Arrangement.spacedBy(Space.md)
                ) { controls() }
            }
        } else {
            val artSize = minOf(maxWidth - Space.md, maxHeight * 0.46f, 380.dp).coerceAtLeast(0.dp)
            Column(
                Modifier.fillMaxWidth().verticalScroll(scroll).padding(vertical = Space.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                artwork(artSize)
                controls()
            }
        }
    }
}

@Composable
private fun PlayerBackdrop(artwork: Uri?, accent: Color, dark: Boolean, lowRam: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val surface = MaterialTheme.colorScheme.surface
    val target = accent.copy(alpha = if (dark) 0.22f else 0.12f).compositeOver(surface)
    val tint by animateColorAsState(target, if (lowRam) snap() else tween(Motion.base), label = "warna latar")
    val image = remember(context, artwork, lowRam) {
        artwork?.let {
            ImageRequest.Builder(context).data(it).size(if (lowRam) 112 else 192).build()
        }
    }
    Box(modifier.background(tint)) {
        if (image != null) {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to tint.copy(alpha = if (dark) 0.70f else 0.76f),
                    0.55f to surface.copy(alpha = if (dark) 0.82f else 0.86f),
                    1f to surface.copy(alpha = 0.96f)
                )
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackSeekBar(duration: Long, playing: Boolean, progress: ProgressState, controller: MediaController?, accent: Color) {
    var scrubbing by remember(controller?.currentMediaItem?.mediaId, duration) { mutableFloatStateOf(-1f) }
    val current = progress.positionMs.longValue.coerceIn(0L, duration)
    val seekable = duration > 0 && controller?.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) == true
    val fraction = when {
        scrubbing >= 0f -> scrubbing
        duration > 0L -> current.toFloat() / duration
        else -> 0f
    }
    val shown = if (scrubbing >= 0f) (scrubbing * duration).toLong() else current
    val colors = MaterialTheme.colorScheme
    val timeStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
    val playedColor = if (seekable) accent else colors.onSurface.copy(alpha = 0.36f)
    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = fraction,
            enabled = seekable,
            onValueChange = { scrubbing = it },
            onValueChangeFinished = {
                if (scrubbing >= 0f) controller?.seekTo((scrubbing * duration).toLong())
                scrubbing = -1f
            },
            thumb = { Box(Modifier.size(14.dp).background(playedColor, CircleShape)) },
            track = { state ->
                WaveSeekTrack(
                    progress = { state.value },
                    playing = playing && scrubbing < 0f,
                    active = playedColor,
                    inactive = colors.onSurface.copy(alpha = 0.24f)
                )
            },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Posisi pemutaran" }
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(enabled = seekable, onClick = { controller?.seekByTenSeconds(-10_000L, duration) }) {
                Icon(Icons.Filled.Replay10, contentDescription = "Mundur 10 detik")
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmtMs(shown), style = timeStyle, color = colors.onSurfaceVariant)
                Text(fmtMs(duration), style = timeStyle, color = colors.onSurfaceVariant)
            }
            IconButton(enabled = seekable, onClick = { controller?.seekByTenSeconds(10_000L, duration) }) {
                Icon(Icons.Filled.Forward10, contentDescription = "Maju 10 detik")
            }
        }
    }
}

private fun MediaController.seekByTenSeconds(deltaMs: Long, duration: Long) {
    seekTo((currentPosition + deltaMs).coerceIn(0L, duration))
}

@Composable
private fun PlayerUtility(
    icon: ImageVector,
    label: String,
    description: String? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(Radius.sm),
        color = Color.Transparent, contentColor = colors.onSurface) {
        Column(
            Modifier.padding(horizontal = Space.xs, vertical = Space.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
