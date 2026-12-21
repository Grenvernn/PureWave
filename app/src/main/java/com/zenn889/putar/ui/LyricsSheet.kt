package com.zenn889.putar.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.data.LyricsLoader
import com.zenn889.putar.ui.theme.Coral
import com.zenn889.putar.ui.theme.FaintInk
import com.zenn889.putar.ui.theme.MutedInk

/**
 * Panel lirik bergulir: baris aktif menyala & otomatis di tengah,
 * ketuk baris untuk melompat ke bagian itu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSheet(
    title: String,
    artist: String,
    lyrics: LyricsLoader.Lyrics?,
    loading: Boolean,
    progress: ProgressState,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var full by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val currentIdx by remember(lyrics, progress) {
        derivedStateOf {
            if (lyrics?.timed == true) {
                val position = progress.positionMs.longValue
                lyrics.lines.indexOfLast { it.timeMs <= position }
            } else -1
        }
    }

    LaunchedEffect(lyrics, currentIdx, full) {
        if (currentIdx >= 0) listState.animateScrollToItem((currentIdx - 2).coerceAtLeast(0))
        else listState.scrollToItem(0)
    }

    val panel: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .then(if (full) Modifier.fillMaxSize().safeDrawingPadding() else Modifier.fillMaxWidth())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lyrics, contentDescription = null, tint = Coral)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Lirik",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { full = !full }) {
                    Text(if (full) "Perkecil" else "Layar penuh")
                }
            }
            Text(
                title.ifBlank { "Lagu tanpa judul" },
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TranslationSearch(title, artist)
            Spacer(Modifier.height(8.dp))

            if (loading) {
                Box(Modifier.fillMaxWidth().height(148.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (lyrics == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Belum ada lirik. PureWave bisa membaca lirik tertanam di MP3 atau file .lrc senama.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (full) Modifier.weight(1f) else Modifier.heightIn(max = 420.dp))
                ) {
                    itemsIndexed(lyrics.lines) { i, line ->
                        val active = i == currentIdx
                        Text(
                            if (lyrics.timed) line.text.ifEmpty { "♪" } else line.text,
                            style = if (full) MaterialTheme.typography.titleLarge
                            else if (active) MaterialTheme.typography.titleMedium
                            else MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = androidx.compose.animation.animateColorAsState(
                                if (active) Coral else MutedInk, label = "Sorotan lirik"
                            ).value,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (lyrics.timed) Modifier.clickable { onSeek(line.timeMs) } else Modifier)
                                .padding(vertical = 7.dp)
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                    if (lyrics.timed) {
                        item {
                            Text("Ketuk baris untuk melompat", style = MaterialTheme.typography.labelSmall, color = FaintInk)
                        }
                    }
                }
            }
        }
    }
    if (full) {
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), content = panel)
        }
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface) { panel() }
    }
}

@Composable
private fun TranslationSearch(title: String, artist: String) {
    val context = LocalContext.current
    var expanded by remember(title, artist) { mutableStateOf(false) }

    fun search(page: String) {
        expanded = false
        val knownArtist = artist.trim().takeUnless { it.equals("Artis tak dikenal", ignoreCase = true) }.orEmpty()
        val query = "terjemahan lirik ${title.trim()} $knownArtist".trimEnd()
        val uri = Uri.parse(page).buildUpon().appendQueryParameter("q", query).build()
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            toast(context, "Tidak ada browser untuk membuka pencarian")
        } catch (_: SecurityException) {
            toast(context, "Pencarian tidak bisa dibuka")
        }
    }

    Box(Modifier.padding(top = 8.dp)) {
        Button(onClick = { expanded = true }, enabled = title.isNotBlank()) {
            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Cari terjemahan lirik")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Google") }, onClick = { search("https://www.google.com/search") })
            DropdownMenuItem(text = { Text("DuckDuckGo") }, onClick = { search("https://duckduckgo.com/") })
        }
    }
}
