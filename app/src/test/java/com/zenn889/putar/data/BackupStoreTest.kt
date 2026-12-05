package com.zenn889.putar.data

import com.zenn889.putar.AudioFxSettings
import com.zenn889.putar.ui.theme.AccentChoice
import com.zenn889.putar.ui.theme.ThemeMode
import com.zenn889.putar.ui.theme.ThemeSettings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupStoreTest {
    private val first = "content://media/external/audio/media/1"
    private val second = "content://media/external/audio/media/2"
    private val backup = BackupData(
        favorites = listOf(second),
        playlists = listOf(Playlist("Mix", listOf(first, second, first))),
        theme = ThemeSettings(ThemeMode.OLED, AccentChoice.SKY, false),
        equalizer = AudioFxSettings(true, "Kustom", listOf(50, 100, 0, -100, -150), 250),
        session = PlaybackSession(listOf(first, second, first), index = 2, positionMs = 29_000L)
    )

    @Test
    fun oldBackupRestoresCollectionOnly() {
        val old = """
            {"app":"PureWave","version":1,"favorites":["$first"],
             "playlists":[{"name":"Mix","uris":["$first","$second"]}]}
        """.trimIndent()
        assertEquals(
            BackupData(listOf(first), listOf(Playlist("Mix", listOf(first, second)))),
            BackupStore.decode(old)
        )
    }

    @Test
    fun versionTwoPreservesQueueOrderAndDuplicateTracks() {
        assertEquals(backup, BackupStore.decode(BackupStore.encode(backup)))
    }

    @Test
    fun backupWithoutActivePlaybackHasNoSession() {
        val withoutSession = backup.copy(session = null)
        assertEquals(withoutSession, BackupStore.decode(BackupStore.encode(withoutSession)))
    }

    @Test
    fun unrelatedJsonAndUnsupportedVersionAreRejected() {
        assertNull(BackupStore.decode("{}"))
        val future = JSONObject(BackupStore.encode(backup)).put("version", 3)
        assertNull(BackupStore.decode(future.toString()))
    }

    @Test
    fun malformedExtrasCannotPartiallyRestoreTheCollection() {
        val invalid = JSONObject(BackupStore.encode(backup))
        invalid.getJSONObject("session").put("index", 99)
        assertNull(BackupStore.decode(invalid.toString()))
        invalid.remove("theme")
        invalid.put("session", JSONObject.NULL)
        assertNull(BackupStore.decode(invalid.toString()))
    }
}
