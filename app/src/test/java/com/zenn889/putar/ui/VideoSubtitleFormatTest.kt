package com.zenn889.putar.ui

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoSubtitleFormatTest {
    @Test
    fun supportedExtensionsWinOverGenericMimeTypes() {
        assertEquals(MimeTypes.APPLICATION_SUBRIP, subtitleMime("film.SRT", "application/octet-stream"))
        assertEquals(MimeTypes.TEXT_VTT, subtitleMime("film.vtt", "text/plain"))
        assertEquals(MimeTypes.APPLICATION_TTML, subtitleMime("film.TTML"))
    }

    @Test
    fun providerMimeAllowsNamesWithoutExtensions() {
        assertEquals(MimeTypes.TEXT_VTT, subtitleMime("Subtitle lokal", MimeTypes.TEXT_VTT))
        assertNull(subtitleMime("gambar.jpg", "image/jpeg"))
        assertNull(subtitleMime("catatan.txt", "text/plain"))
    }
}
