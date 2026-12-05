package com.zenn889.putar.data

import android.content.Context
import com.zenn889.putar.AudioFx
import com.zenn889.putar.AudioFxSettings
import com.zenn889.putar.ui.theme.AccentChoice
import com.zenn889.putar.ui.theme.ThemeMode
import com.zenn889.putar.ui.theme.ThemeSettings
import com.zenn889.putar.ui.theme.readThemeSettings
import com.zenn889.putar.ui.theme.saveThemeSettings
import org.json.JSONArray
import org.json.JSONObject

internal data class BackupData(
    val favorites: List<String>,
    val playlists: List<Playlist>,
    val theme: ThemeSettings? = null,
    val equalizer: AudioFxSettings? = null,
    val session: PlaybackSession? = null
)

internal object BackupStore {
    private const val APP = "PureWave"
    private const val VERSION = 2

    fun snapshot(context: Context, session: PlaybackSession?) = BackupData(
        favorites = FavStore.load(context).sorted(),
        playlists = PlaylistStore.list(context),
        theme = readThemeSettings(context),
        equalizer = AudioFx.settings(context),
        session = session
    )

    fun encode(backup: BackupData): String = JSONObject().apply {
        put("app", APP)
        put("version", VERSION)
        put("favorites", JSONArray(backup.favorites))
        put("playlists", JSONArray(backup.playlists.map { playlist ->
            JSONObject().put("name", playlist.name).put("uris", JSONArray(playlist.uris))
        }))
        put("theme", requireNotNull(backup.theme).let { theme ->
            JSONObject().put("mode", theme.mode.key)
                .put("accent", theme.accent.key)
                .put("dynamic", theme.dynamic)
        })
        put("equalizer", requireNotNull(backup.equalizer).let { eq ->
            JSONObject().put("enabled", eq.enabled).put("preset", eq.preset)
                .put("bands", JSONArray(eq.bands)).put("bass", eq.bass)
        })
        put("session", backup.session?.let { session ->
            JSONObject().put("uris", JSONArray(session.uris)).put("index", session.index)
                .put("positionMs", session.positionMs)
        } ?: JSONObject.NULL)
    }.toString(2)

    fun decode(text: String): BackupData? = runCatching {
        val root = JSONObject(text)
        require(root.getString("app") == APP)
        val version = root.getInt("version")
        require(version in 1..VERSION)
        val favorites = root.getJSONArray("favorites").readUris()
        val rawPlaylists = root.getJSONArray("playlists")
        val playlists = List(rawPlaylists.length()) { index ->
            val entry = rawPlaylists.getJSONObject(index)
            val name = (entry.get("name") as String).trim()
            require(name.isNotEmpty())
            Playlist(name, entry.getJSONArray("uris").readUris())
        }
        if (version == 1) return@runCatching BackupData(favorites, playlists)

        val theme = root.getJSONObject("theme").let { entry ->
            ThemeSettings(
                ThemeMode.entries.first { it.key == entry.getString("mode") },
                AccentChoice.entries.first { it.key == entry.getString("accent") },
                entry.getBoolean("dynamic")
            )
        }
        val equalizer = root.getJSONObject("equalizer").let { entry ->
            val rawBands = entry.getJSONArray("bands")
            require(rawBands.length() == AudioFx.BAND_COUNT)
            val bands = List(rawBands.length()) { index -> rawBands.getInt(index).coerceIn(-1500, 1500) }
            val preset = entry.getString("preset")
            require(preset == "Kustom" || preset in AudioFx.PRESET_NAMES)
            AudioFxSettings(entry.getBoolean("enabled"), preset, bands, entry.getInt("bass").coerceIn(0, 1000))
        }
        require(root.has("session"))
        val session = if (root.isNull("session")) null else root.getJSONObject("session").let { entry ->
            val uris = entry.getJSONArray("uris").readUris()
            val index = entry.getInt("index")
            require(index in uris.indices)
            PlaybackSession(uris, index, entry.getLong("positionMs").coerceAtLeast(0L))
        }
        BackupData(favorites, playlists, theme, equalizer, session)
    }.getOrNull()

    fun apply(context: Context, backup: BackupData) {
        FavStore.replaceAll(context, backup.favorites)
        PlaylistStore.replaceAll(context, backup.playlists)
        backup.theme?.let { saveThemeSettings(context, it) }
        backup.equalizer?.let { AudioFx.restoreSettings(context, it) }
    }

    private fun JSONArray.readUris(): List<String> = List(length()) { index ->
        (get(index) as String).also { require(it.isNotBlank()) }
    }
}
