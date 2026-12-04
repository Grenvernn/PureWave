package com.zenn889.putar.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedLyricsTest {
    @Test
    fun extractsLyricsFromAnId3v23Tag() {
        val payload = byteArrayOf(3) + "ind\u0000Halo dari PureWave".toByteArray()
        val frame = "USLT".toByteArray() + byteArrayOf(0, 0, 0, payload.size.toByte(), 0, 0) + payload
        val header = "ID3".toByteArray() + byteArrayOf(3, 0, 0, 0, 0, 0, frame.size.toByte())

        assertEquals("Halo dari PureWave", LyricsLoader.readEmbedded((header + frame).inputStream()))
    }

    @Test
    fun decodesUtf8PayloadAfterItsDescription() {
        val frame = byteArrayOf(3) + "indketerangan\u0000Bait pertama\nBait kedua".toByteArray()

        assertEquals("Bait pertama\nBait kedua", decodeEmbeddedLyricsFrame(frame))
    }

    @Test
    fun inheritsLittleEndianWhenOnlyDescriptionHasABom() {
        val frame = byteArrayOf(1) + "ind".toByteArray() + byteArrayOf(0xff.toByte(), 0xfe.toByte()) +
            "deskripsi\u0000".toByteArray(Charsets.UTF_16LE) + "Satu bait".toByteArray(Charsets.UTF_16LE)

        assertEquals("Satu bait", decodeEmbeddedLyricsFrame(frame))
    }

    @Test
    fun rejectsTruncatedDescriptionsAndInvalidEncodings() {
        assertNull(decodeEmbeddedLyricsFrame(byteArrayOf(1, 0, 0, 0, 1, 0, 0)))
        assertNull(decodeEmbeddedLyricsFrame(byteArrayOf(4) + "ind\u0000teks".toByteArray()))
    }

    @Test
    fun distinguishesTimedAndPlainLyrics() {
        val synced = requireNotNull(LyricsLoader.fromText("[ar:Artis]\n[00:16.50]Awal\n[01:00]Akhir"))
        val plain = requireNotNull(LyricsLoader.fromText("Awal\n\nAkhir"))

        assertTrue(synced.timed)
        assertEquals(listOf(16_500L, 60_000L), synced.lines.map { it.timeMs })
        assertFalse(plain.timed)
        assertEquals(listOf("Awal", "", "Akhir"), plain.lines.map { it.text })
        assertNull(LyricsLoader.fromText("[ar:Artis]"))
    }
}
