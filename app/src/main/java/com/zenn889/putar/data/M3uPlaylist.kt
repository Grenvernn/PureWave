package com.zenn889.putar.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.util.Locale

internal object M3uPlaylist {
    const val MIME_TYPE = "application/vnd.apple.mpegurl"
    private const val MAX_BYTES = 2 * 1024 * 1024

    data class Imported(val uris: List<String>, val missing: Int)

    fun read(stream: InputStream, library: List<Track>): Imported {
        val data = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val size = stream.read(buffer)
            if (size < 0) break
            if (data.size() + size > MAX_BYTES) throw IOException("Playlist terlalu besar")
            data.write(buffer, 0, size)
        }
        val bytes = data.toByteArray()
        val text = try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            bytes.toString(Charsets.ISO_8859_1)
        }
        return parse(text, library)
    }

    fun parse(text: String, library: List<Track>): Imported {
        val byUri = library.associateBy { it.contentUri }
        val byExactPath = library.mapNotNull { track -> track.filePath?.let { it to track } }.toMap()
        val byFilename = library.mapNotNull { track ->
            track.filePath?.let(::pathParts)?.takeIf { it.isNotEmpty() }?.let { it to track }
        }.groupBy { it.first.last() }
        val uris = linkedSetOf<String>()
        var missing = 0

        for (raw in text.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            if (line.isBlank() || line.startsWith('#')) continue
            val reference = line.removeSurrounding("\"")
            val track = byUri[reference] ?: localPath(reference)?.let { path ->
                byExactPath[path] ?: matchPath(path, byFilename)
            }
            if (track != null) uris.add(track.contentUri) else missing++
        }
        return Imported(uris.toList(), missing)
    }

    fun encode(tracks: List<Track>): String = buildString {
        appendLine("#EXTM3U")
        for (track in tracks) {
            val label = "${track.displayArtist} - ${track.title}".replace(lineBreak, " ")
            appendLine("#EXTINF:${track.durationMs / 1000L},$label")
            val path = track.filePath?.takeIf { it.isNotBlank() && !lineBreak.containsMatchIn(it) }
            appendLine(path ?: track.contentUri)
        }
    }

    fun filename(name: String): String =
        name.replace(invalidFilename, "_").trim().take(80).ifBlank { "Playlist" } + ".m3u8"

    private val lineBreak = Regex("[\\r\\n]")
    private val invalidFilename = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

    private fun localPath(reference: String): String? = when {
        reference.startsWith("file:", ignoreCase = true) -> runCatching { URI(reference).path }.getOrNull()
        reference.contains("://") || reference.startsWith("content:", ignoreCase = true) -> null
        else -> reference
    }

    private fun pathParts(path: String): List<String> = buildList {
        for (part in path.replace('\\', '/').split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (isNotEmpty()) removeAt(lastIndex) else Unit
                else -> add(part.lowercase(Locale.ROOT))
            }
        }
    }

    private fun matchPath(path: String, byFilename: Map<String, List<Pair<List<String>, Track>>>): Track? {
        val parts = pathParts(path).asReversed()
        val filename = parts.firstOrNull() ?: return null
        val candidates = byFilename[filename] ?: return null
        var best: Track? = null
        var bestScore = 0
        for ((other, track) in candidates) {
            val score = parts.zip(other.asReversed()).takeWhile { (a, b) -> a == b }.size
            when {
                score > bestScore -> {
                    bestScore = score
                    best = track
                }
                score == bestScore -> best = null
            }
        }
        return best
    }
}
