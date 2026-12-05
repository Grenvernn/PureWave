package com.zenn889.putar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.ui.theme.CoralBright
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space

@Composable
internal fun VideoTitleBar(
    title: String,
    index: Int,
    total: Int,
    onBack: () -> Unit,
    onLock: () -> Unit,
    onPip: (() -> Unit)?
) {
    VideoPanel {
        Row(
            modifier = Modifier.padding(vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title.ifBlank { "Video tanpa judul" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (total > 1) {
                    Text(
                        "${index + 1} dari $total video",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
            if (onPip != null) {
                IconButton(onClick = onPip) {
                    Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                }
            }
            IconButton(onClick = onLock) {
                Icon(Icons.Filled.Lock, contentDescription = "Kunci layar", tint = Color.White)
            }
        }
    }
}

@Composable
internal fun VideoControlPanel(
    durationMs: Long,
    readPosition: () -> Long,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    speed: Float,
    fit: FitMode,
    subtitles: Boolean,
    onSpeed: () -> Unit,
    onFit: () -> Unit,
    onSubtitles: (Boolean) -> Unit,
    onTracks: () -> Unit,
    playbackControls: @Composable () -> Unit
) {
    VideoPanel {
        BoxWithConstraints(Modifier.padding(horizontal = Space.sm, vertical = Space.xs)) {
            val timeline: @Composable () -> Unit = {
                VideoTimeline(
                    durationMs, readPosition, onSeekChange, onSeekFinished, speed, fit, subtitles,
                    onSpeed, onFit, onSubtitles, onTracks
                )
            }
            if (maxWidth >= 560.dp) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) { timeline() }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { playbackControls() }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    timeline()
                    playbackControls()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoTimeline(
    durationMs: Long,
    readPosition: () -> Long,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    speed: Float,
    fit: FitMode,
    subtitles: Boolean,
    onSpeed: () -> Unit,
    onFit: () -> Unit,
    onSubtitles: (Boolean) -> Unit,
    onTracks: () -> Unit
) {
    val accent = CoralBright
    val position = readPosition().coerceIn(0L, durationMs)
    val fraction = if (durationMs > 0L) (position.toDouble() / durationMs).toFloat() else 0f
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Slider(
            value = fraction,
            enabled = durationMs > 0L,
            onValueChange = { onSeekChange((it.toDouble() * durationMs).toLong()) },
            onValueChangeFinished = onSeekFinished,
            thumb = {
                Box(Modifier.size(12.dp).background(accent, CircleShape))
            },
            track = { state ->
                WaveSeekTrack(
                    progress = { state.value },
                    active = accent,
                    inactive = Color.White.copy(alpha = 0.25f),
                    height = 12.dp
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = Space.xs)
                .semantics { contentDescription = "Posisi video" }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${fmtMs(position)} / ${fmtMs(durationMs)}",
                modifier = Modifier.weight(1f),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(
                onClick = onSpeed,
                contentPadding = PaddingValues(horizontal = Space.sm),
                modifier = Modifier.semantics { contentDescription = "Kecepatan putar ${fmtSpeed(speed)}" }
            ) {
                Text(fmtSpeed(speed), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onFit,
                contentPadding = PaddingValues(horizontal = Space.sm),
                modifier = Modifier.semantics { contentDescription = "Tampilan video ${fit.desc}" }
            ) {
                Text(fit.label, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            IconToggleButton(checked = subtitles, onCheckedChange = onSubtitles) {
                Icon(
                    if (subtitles) Icons.Filled.Subtitles else Icons.Filled.SubtitlesOff,
                    contentDescription = "Subtitle",
                    tint = if (subtitles) accent else Color.White
                )
            }
            IconButton(onClick = onTracks) {
                Icon(Icons.Filled.Tune, contentDescription = "Trek audio dan subtitle", tint = Color.White)
            }
        }
    }
}

@Composable
internal fun VideoTransport(
    playing: Boolean,
    previousAvailable: Boolean,
    nextAvailable: Boolean,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    onNext: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val secondary = IconButtonDefaults.iconButtonColors(
        contentColor = Color.White,
        disabledContentColor = Color.White.copy(alpha = 0.35f)
    )
    Row(
        modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth().padding(bottom = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = previousAvailable,
            colors = secondary,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Video sebelumnya")
        }
        IconButton(onClick = onRewind, colors = secondary, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Replay10, contentDescription = "Mundur 10 detik")
        }
        Box(modifier = Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
            FilledIconButton(
                onClick = onPlayPause,
                modifier = Modifier.size(54.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Jeda" else "Putar",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        IconButton(onClick = onForward, colors = secondary, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Forward10, contentDescription = "Maju 10 detik")
        }
        IconButton(onClick = onNext, enabled = nextAvailable, colors = secondary, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Video berikutnya")
        }
    }
}

@Composable
internal fun VideoNextPrompt(seconds: Int, onNext: () -> Unit, onCancel: () -> Unit) {
    VideoPanel {
        Row(
            modifier = Modifier.padding(start = Space.md, end = Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Video berikutnya dalam $seconds dtk",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onNext) { Text("Putar", color = CoralBright) }
            TextButton(onClick = onCancel) { Text("Batal", color = Color.White) }
        }
    }
}

@Composable
private fun VideoPanel(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(Radius.lg),
        color = Color(0xDB16161C),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        content = content
    )
}
