package com.zenn889.putar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenn889.putar.ui.theme.Coral
import com.zenn889.putar.ui.theme.MutedInk
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space

@Composable
internal fun LibraryHeader(
    tab: LibraryTab,
    totalSongs: Int,
    rootSongs: Int,
    rootAlbums: Int,
    rootArtists: Int,
    rootFolders: Int,
    rootVideos: Int,
    rootFavs: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onPlayAllShuffled: () -> Unit,
    onTabSelect: (LibraryTab) -> Unit,
    showSort: Boolean,
    sortChoice: SortOption,
    onSortChange: (SortOption) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val count = when (tab) {
        LibraryTab.LAGU -> rootSongs
        LibraryTab.ALBUM -> rootAlbums
        LibraryTab.ARTIS -> rootArtists
        LibraryTab.FOLDER -> rootFolders
        LibraryTab.VIDEO -> rootVideos
        LibraryTab.FAVORIT -> rootFavs
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.lg).padding(top = 10.dp, bottom = Space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radius.md))
                    .background(Brush.linearGradient(listOf(colors.primary, colors.primary.copy(alpha = 0.77f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(Space.md))
            Text(
                "PureWave",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface
            )
            if (showSort) {
                SortMenuButton(current = sortChoice, onSelect = onSortChange)
            }
            IconButton(
                onClick = onOpenSettings,
                colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceVariant.copy(alpha = 0.58f))
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Setelan", tint = colors.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(Space.md))

        // --- kolom pencarian berbentuk pil ---
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Cari di pustaka", color = colors.onSurfaceVariant) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedInk) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Bersihkan", tint = colors.onSurfaceVariant)
                    }
                }
            },
            shape = RoundedCornerShape(Radius.lg),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outlineVariant.copy(alpha = 0.6f),
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.45f),
                cursorColor = Coral,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (query.isBlank()) {
            if (tab != LibraryTab.LAGU) {
                Row(
                    Modifier.fillMaxWidth().padding(top = Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tab.label,
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant
                    )
                    if (rootSongs > 0) {
                        IconButton(onClick = onPlayAllShuffled) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Acak semua lagu")
                        }
                    }
                }
            } else if (rootSongs < totalSongs) {
                Text(
                    "$rootSongs dari $totalSongs lagu",
                    modifier = Modifier.padding(top = Space.sm),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            return@Column
        }

        Spacer(Modifier.height(Space.sm))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            item { StatChip("Lagu", rootSongs, tab == LibraryTab.LAGU) { onTabSelect(LibraryTab.LAGU) } }
            item { StatChip("Album", rootAlbums, tab == LibraryTab.ALBUM) { onTabSelect(LibraryTab.ALBUM) } }
            item { StatChip("Artis", rootArtists, tab == LibraryTab.ARTIS) { onTabSelect(LibraryTab.ARTIS) } }
            item { StatChip("Folder", rootFolders, tab == LibraryTab.FOLDER) { onTabSelect(LibraryTab.FOLDER) } }
            item { StatChip("Video", rootVideos, tab == LibraryTab.VIDEO) { onTabSelect(LibraryTab.VIDEO) } }
            item { StatChip("Favorit", rootFavs, tab == LibraryTab.FAVORIT) { onTabSelect(LibraryTab.FAVORIT) } }
            if (rootSongs > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        modifier = Modifier.clickable(onClick = onPlayAllShuffled)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Shuffle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Acak semua",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        val info = if (tab == LibraryTab.LAGU) "$rootSongs dari $totalSongs lagu"
        else "$count ${tab.label.lowercase()} cocok"
        Text(
            info,
            style = MaterialTheme.typography.bodySmall,
            color = MutedInk,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Radius.pill),
        color = if (selected) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.sizeIn(minHeight = 44.dp).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.lg, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface
            )
            Spacer(Modifier.width(6.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
            )
        }
    }
}
