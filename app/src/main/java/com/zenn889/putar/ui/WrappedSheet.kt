package com.zenn889.putar.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zenn889.putar.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WrappedSheet(tracks: List<Track>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val history by produceState<Map<String, Map<String, Long>>?>(null) {
        value = withContext(Dispatchers.IO) {
            val periods = mutableMapOf<String, MutableMap<String, Long>>()
            context.getSharedPreferences("wrapped", Context.MODE_PRIVATE).all.forEach { (key, ms) ->
                if (ms is Long && key.getOrNull(7) == '|') {
                    val id = key.substring(8)
                    for (period in listOf(key.take(7), key.take(4))) {
                        val totals = periods.getOrPut(period) { mutableMapOf() }
                        totals[id] = (totals[id] ?: 0L) + ms
                    }
                }
            }
            periods
        }
    }
    val byId = remember(tracks) { tracks.associateBy { it.contentUri } }
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PureWave Wrapped", style = MaterialTheme.typography.headlineSmall)
            val data = history
            if (data == null) {
                CircularProgressIndicator()
            } else if (data.isEmpty()) {
                Text("Dengarkan musik selama 20 detik untuk memulai rekap bulanan dan tahunan.")
            } else {
                val periods = remember(data) { data.keys.sortedDescending() }
                var selected by remember(periods) { mutableStateOf(periods.first()) }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { period ->
                        FilterChip(selected = period == selected, onClick = { selected = period },
                            label = { Text(periodLabel(period)) })
                    }
                }
                val totals = data.getValue(selected)
                val ranked = remember(totals, byId) {
                    totals.entries.sortedByDescending { it.value }.mapNotNull { entry ->
                        byId[entry.key]?.let { it to entry.value }
                    }
                }
                val artist = remember(ranked) {
                    ranked.groupBy { it.first.displayArtist }
                        .maxByOrNull { group -> group.value.sumOf { it.second } }?.key
                }
                val colors = MaterialTheme.colorScheme
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(
                    colors.primaryContainer, colors.surfaceVariant)), RoundedCornerShape(20.dp)).padding(20.dp)) {
                    Text(durationLabel(totals.values.sum()), style = MaterialTheme.typography.headlineMedium,
                        color = colors.onPrimaryContainer)
                    Text("${totals.size} lagu", color = colors.onPrimaryContainer)
                    if (artist != null) Text("Artis teratas · $artist", color = colors.onSurfaceVariant)
                }
                if (ranked.isNotEmpty()) Text("Paling lama didengar", style = MaterialTheme.typography.titleMedium)
                ranked.take(5).forEachIndexed { index, (track, ms) ->
                    Text("${index + 1}. ${track.title} · ${durationLabel(ms)}")
                }
                Text("Dihitung sejak pembaruan v2.26.0. Peringkat mengikuti lagu yang masih ada di pustaka.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun durationLabel(ms: Long) =
    if (ms < 60_000L) "${ms / 1000} detik" else "${ms / 60_000} menit"

private fun periodLabel(period: String): String {
    if (period.length == 4) return "Tahun $period"
    val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(period) ?: return period
    return SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(date)
}
