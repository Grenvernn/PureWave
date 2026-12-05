package com.zenn889.putar.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import java.util.Locale

internal data class VideoSubtitle(val uri: Uri, val name: String, val mimeType: String)

internal fun subtitleMime(name: String, documentType: String? = null): String? =
    when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "srt" -> MimeTypes.APPLICATION_SUBRIP
        "vtt" -> MimeTypes.TEXT_VTT
        "ttml" -> MimeTypes.APPLICATION_TTML
        else -> documentType?.takeIf {
            it == MimeTypes.APPLICATION_SUBRIP || it == MimeTypes.TEXT_VTT || it == MimeTypes.APPLICATION_TTML
        }
    }

internal fun readVideoSubtitle(context: Context, uri: Uri): VideoSubtitle? = runCatching {
    val resolver = context.contentResolver
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Subtitle"
    val mime = subtitleMime(name, resolver.getType(uri)) ?: return@runCatching null
    resolver.openAssetFileDescriptor(uri, "r")?.use { VideoSubtitle(uri, name, mime) }
}.getOrNull()

private data class AudioOption(
    val choice: TrackSelectionOverride,
    val label: String,
    val channels: Int
)

private fun audioOptions(tracks: Tracks): List<AudioOption> = buildList {
    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_AUDIO) continue
        for (index in 0 until group.length) {
            if (!group.isTrackSupported(index)) continue
            val format = group.getTrackFormat(index)
            val language = format.language?.takeUnless { it.isBlank() || it == "und" }
                ?.let { Locale.forLanguageTag(it).displayLanguage.takeIf(String::isNotBlank) ?: it }
            add(AudioOption(
                TrackSelectionOverride(group.mediaTrackGroup, index),
                format.label?.takeIf(String::isNotBlank) ?: language ?: "Trek ${size + 1}",
                format.channelCount
            ))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoTrackSheet(
    tracks: Tracks,
    audioOverride: TrackSelectionOverride?,
    subtitle: VideoSubtitle?,
    hasManualSubtitle: Boolean,
    onSelectAudio: (TrackSelectionOverride?) -> Unit,
    onPickSubtitle: () -> Unit,
    onUseAutomaticSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val options = remember(tracks) { audioOptions(tracks) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = Space.lg).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            Text("Audio & subtitle", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(Radius.lg),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(Space.sm).selectableGroup()) {
                    Row(
                        Modifier.padding(Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AudioFile, null, tint = colors.primary)
                        Text("Trek audio", style = MaterialTheme.typography.titleSmall)
                    }
                    if (options.isEmpty()) {
                        Text("Trek audio belum tersedia", Modifier.padding(Space.sm), color = colors.onSurfaceVariant)
                    } else {
                        TrackOption("Otomatis", audioOverride == null) { onSelectAudio(null) }
                        options.forEachIndexed { index, option ->
                            val detail = if (option.channels > 0) " · ${option.channels} kanal" else ""
                            TrackOption("${index + 1}. ${option.label}$detail", option.choice == audioOverride) {
                                onSelectAudio(option.choice)
                            }
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(Radius.lg),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(Space.md),
                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Subtitles, null, tint = colors.primary)
                        Text("Subtitle", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        subtitle?.name ?: "Tertanam atau file senama",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onPickSubtitle, modifier = Modifier.fillMaxWidth()) {
                        Text("Pilih file subtitle")
                    }
                    Text("Format SRT, VTT, dan TTML", style = MaterialTheme.typography.labelMedium)
                    if (hasManualSubtitle) {
                        TextButton(onClick = onUseAutomaticSubtitle) { Text("Gunakan subtitle otomatis") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.sm))
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            RadioButton(selected = selected, onClick = null)
        }
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
