package com.zenn889.putar.ui

import com.zenn889.putar.ui.theme.LocalLiquidGlass
import com.zenn889.putar.ui.theme.glassReflection
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenn889.putar.ui.theme.Elev
import com.zenn889.putar.ui.theme.Motion
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.ui.theme.rememberIsLowRamDevice

private fun LibraryTab.icon(): ImageVector = when (this) {
    LibraryTab.LAGU -> Icons.Filled.MusicNote
    LibraryTab.ALBUM -> Icons.Filled.Album
    LibraryTab.ARTIS -> Icons.Filled.People
    LibraryTab.FOLDER -> Icons.Filled.Folder
    LibraryTab.VIDEO -> Icons.Filled.Movie
    LibraryTab.FAVORIT -> Icons.Filled.Favorite
}

@Composable
fun PureWaveBottomBar(current: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val lowRam = rememberIsLowRamDevice()
    Surface(
        color = colors.surfaceVariant.copy(alpha = 0.83f),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(Radius.lg),
        shadowElevation = Elev.card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.sm)
            .padding(bottom = Space.sm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassReflection(LocalLiquidGlass.current)
                .selectableGroup()
                .padding(horizontal = Space.xs, vertical = Space.xs)
        ) {
            LibraryTab.entries.forEach { tab ->
                val selected = tab == current
                val indicator by animateColorAsState(
                    targetValue = if (selected) colors.primaryContainer else Color.Transparent,
                    animationSpec = if (lowRam) snap() else tween(Motion.quick),
                    label = "tabIndicator"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(Radius.md))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(vertical = Space.xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 26.dp)
                            .background(indicator, RoundedCornerShape(Radius.pill)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            tab.icon(),
                            contentDescription = null,
                            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
