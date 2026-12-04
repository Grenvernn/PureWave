package com.zenn889.putar.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.BinaryFrame
import androidx.media3.extractor.metadata.id3.Id3Decoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.io.InputStream

/** Lirik lokal, dari file .lrc atau tag ID3 lagu. */
object LyricsLoader {

    data class Line(val timeMs: Long, val text: String)
    data class Lyrics(val lines: List<Line>, val timed: Boolean)

    private const val MAX_TAG_BYTES = 8 * 1024 * 1024
    private val timestamp = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val metadataLine = Regex("^\\[[A-Za-z]+:.*]$")

    /** Cari file .lrc dengan nama sama seperti lagu (beberapa variasi kapital). */
    private fun lrcFile(filePath: String?): File? {
        if (filePath.isNullOrEmpty()) return null
        val f = File(filePath)
        val base = f.absolutePath.substringBeforeLast('.', f.absolutePath)
        val candidates = listOf("$base.lrc", "$base.LRC", "$base.Lrc")
        return candidates.map { File(it) }.firstOrNull { it.isFile && it.canRead() }
    }

    suspend fun load(context: Context, uri: Uri?, filePath: String?): Lyrics? =
        withContext(Dispatchers.IO) {
            val localPath = filePath ?: uri?.takeIf { it.scheme == ContentResolver.SCHEME_FILE }?.path
            val sidecar = lrcFile(localPath)?.takeIf { it.length() <= MAX_TAG_BYTES }?.let { file ->
                runCatching { file.readText(Charsets.UTF_8) }.getOrNull()?.let(::fromText)
            }
            sidecar ?: runCatching {
                val localUri = uri?.takeIf {
                    it.scheme == ContentResolver.SCHEME_CONTENT || it.scheme == ContentResolver.SCHEME_FILE
                }
                localUri?.let { context.contentResolver.openInputStream(it) }
                    ?.use(::readEmbedded)?.let(::fromText)
            }.getOrNull()
        }

    internal fun fromText(text: String): Lyrics? {
        val clean = text.trim('\uFEFF', '\u0000', ' ', '\t', '\r', '\n')
        if (clean.isBlank()) return null
        val timed = parse(clean)
        if (timed.isNotEmpty()) return Lyrics(timed, timed = true)
        val lines = clean.lineSequence().filterNot { metadataLine.matches(it.trim()) }
            .map { Line(0L, it.trimEnd()) }.toList()
        return lines.takeIf { entries -> entries.any { it.text.isNotBlank() } }?.let { Lyrics(it, timed = false) }
    }

    @OptIn(UnstableApi::class)
    internal fun readEmbedded(stream: InputStream): String? {
        val input = DataInputStream(stream)
        val header = ByteArray(10)
        input.readFully(header)
        if (String(header, 0, 3, Charsets.US_ASCII) != "ID3") return null
        var length = 0
        for (i in 6..9) {
            val next = header[i].toInt()
            if (next < 0) return null
            length = (length shl 7) or next
        }
        if (length !in 1..MAX_TAG_BYTES) return null
        val bytes = header.copyOf(header.size + length)
        input.readFully(bytes, header.size, length)
        val metadata = Id3Decoder { version, a, b, c, d ->
            a == 'U'.code && if (version == 2) {
                b == 'L'.code && c == 'T'.code
            } else {
                b == 'S'.code && c == 'L'.code && d == 'T'.code
            }
        }.decode(bytes, bytes.size) ?: return null
        for (i in 0 until metadata.length()) {
            val frame = metadata[i] as? BinaryFrame ?: continue
            decodeEmbeddedLyricsFrame(frame.data)?.let { return it }
        }
        return null
    }

    /** Parse format LRC: [mm:ss.xx] teks (boleh beberapa tag per baris). */
    fun parse(text: String): List<Line> {
        val out = ArrayList<Line>()
        text.lineSequence().forEach { raw ->
            val matches = timestamp.findAll(raw).toList()
            if (matches.isEmpty()) return@forEach
            val content = raw.substring(matches.last().range.last + 1).trim()
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val ms = when {
                    fracRaw.isEmpty() -> 0L
                    fracRaw.length == 1 -> fracRaw.toLong() * 100L
                    fracRaw.length == 2 -> fracRaw.toLong() * 10L
                    else -> fracRaw.substring(0, 3).toLong()
                }
                out.add(Line(min * 60_000L + sec * 1000L + ms, content))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** File subtitle (.srt / .vtt) dengan nama sama seperti video. */
    fun subtitleFile(filePath: String?): File? {
        if (filePath.isNullOrEmpty()) return null
        val f = File(filePath)
        val base = f.absolutePath.substringBeforeLast('.', f.absolutePath)
        val candidates = listOf(
            "$base.srt", "$base.SRT", "$base.vtt", "$base.VTT", "$base.ttml"
        )
        return candidates.map { File(it) }.firstOrNull { it.isFile && it.canRead() }
    }
}

/** Muatan ID3 USLT: encoding, kode bahasa, deskripsi, lalu teks lirik. */
internal fun decodeEmbeddedLyricsFrame(data: ByteArray): String? {
    if (data.size < 6) return null
    val encoding = data[0].toInt()
    val terminatorSize = if (encoding == 1 || encoding == 2) 2 else 1
    val charset = when (encoding) {
        0 -> Charsets.ISO_8859_1
        1 -> Charsets.UTF_16
        2 -> Charsets.UTF_16BE
        3 -> Charsets.UTF_8
        else -> return null
    }
    val end = (4..(data.size - terminatorSize) step terminatorSize).firstOrNull { i ->
        data[i] == 0.toByte() && (terminatorSize == 1 || data[i + 1] == 0.toByte())
    } ?: return null
    val textOffset = end + terminatorSize
    val hasTextBom = textOffset + 1 < data.size &&
        ((data[textOffset] == 0xff.toByte() && data[textOffset + 1] == 0xfe.toByte()) ||
            (data[textOffset] == 0xfe.toByte() && data[textOffset + 1] == 0xff.toByte()))
    val textCharset = if (encoding == 1 && !hasTextBom && end >= 6 &&
        data[4] == 0xff.toByte() && data[5] == 0xfe.toByte()
    ) Charsets.UTF_16LE else charset
    return String(data, textOffset, data.size - textOffset, textCharset)
        .trim('\uFEFF', '\u0000', ' ', '\t', '\r', '\n').takeIf { it.isNotBlank() }
}
