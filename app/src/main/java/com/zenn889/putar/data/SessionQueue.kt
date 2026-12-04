package com.zenn889.putar.data

internal data class RestoredSessionQueue(
    val tracks: List<Track>,
    val index: Int,
    val positionMs: Long,
)

internal fun restoreSessionQueue(
    uris: List<String>,
    savedIndex: Int,
    savedPositionMs: Long,
    tracksByUri: Map<String, Track>,
): RestoredSessionQueue? {
    val available = uris.mapIndexedNotNull { index, uri ->
        tracksByUri[uri]?.let { IndexedValue(index, it) }
    }
    if (available.isEmpty()) return null

    // Pilih lagu yang sama, lalu lagu berikutnya, atau lagu terakhir yang tersisa.
    val index = available.indexOfFirst { it.index >= savedIndex }
        .takeIf { it >= 0 } ?: available.lastIndex
    val position = if (available[index].index == savedIndex) savedPositionMs.coerceAtLeast(0L) else 0L
    return RestoredSessionQueue(available.map { it.value }, index, position)
}
