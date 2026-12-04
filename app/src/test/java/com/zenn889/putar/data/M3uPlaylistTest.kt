package com.zenn889.putar.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistTest {
    private val live = track(1, "/storage/emulated/0/Music/Live/Malam.mp3")
    private val studio = track(2, "/storage/emulated/0/Music/Studio/Malam.mp3")
    private val cafe = track(3, "/storage/emulated/0/Music/Café Baru.mp3")
    private val library = listOf(live, studio, cafe)

    @Test
    fun importsWindowsPathsAndFileUrisInOriginalOrder() {
        val input = "\uFEFF#EXTM3U\r\n#EXTINF:120,Judul\r\n" +
            "C:\\Music\\Studio\\Malam.mp3\r\n" +
            "file:///storage/emulated/0/Music/Caf%C3%A9%20Baru.mp3\r\n" + live.contentUri

        assertEquals(M3uPlaylist.Imported(listOf(studio.contentUri, cafe.contentUri, live.contentUri), 0),
            M3uPlaylist.parse(input, library))
    }

    @Test
    fun skipsUnknownRemoteAndAmbiguousEntries() {
        val input = "Malam.mp3\nhttps://example.org/Live/Malam.mp3\nTidakAda.mp3\n../Live/Malam.mp3\n"

        assertEquals(M3uPlaylist.Imported(listOf(live.contentUri), 3), M3uPlaylist.parse(input, library))
    }

    @Test
    fun acceptsLegacyLatinOneAndDeduplicatesMatches() {
        val input = "Music/Café Baru.mp3\n" + cafe.contentUri
        val imported = M3uPlaylist.read(input.toByteArray(Charsets.ISO_8859_1).inputStream(), library)

        assertEquals(M3uPlaylist.Imported(listOf(cafe.contentUri), 0), imported)
    }

    @Test
    fun exportedPlaylistRoundTripsWhenSomeSongsOnlyHaveMediaUris() {
        val uriOnly = track(4, null).copy(title = "Satu\nBaris")
        val exported = M3uPlaylist.encode(listOf(live, uriOnly))

        assertTrue(exported.startsWith("#EXTM3U\n"))
        assertFalse(exported.contains("Satu\nBaris"))
        assertEquals(M3uPlaylist.Imported(listOf(live.contentUri, uriOnly.contentUri), 0),
            M3uPlaylist.parse(exported, library + uriOnly))
    }

    private fun track(id: Long, path: String?) =
        Track(id, "content://media/external/audio/media/$id", "Lagu", "Artis", 120_000, null, filePath = path)
}
