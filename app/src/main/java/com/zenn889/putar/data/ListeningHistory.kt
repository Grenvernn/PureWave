package com.zenn889.putar.data

import android.content.Context
import android.os.SystemClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class ListeningHistory(context: Context) {
    private val prefs = context.getSharedPreferences("wrapped", Context.MODE_PRIVATE)
    private var track: String? = null
    private var started = 0L

    fun checkpoint() {
        if (SystemClock.elapsedRealtime() - started >= 20_000L) update(track)
    }

    // Use elapsed time so seeks and changes in playback speed do not inflate listening time.
    fun update(next: String?) {
        val now = SystemClock.elapsedRealtime()
        val elapsed = now - started
        track?.let { id ->
            if (elapsed > 0L) {
                val period = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                val key = "$period|$id"
                prefs.edit().putLong(key, prefs.getLong(key, 0L) + elapsed).apply()
            }
        }
        track = next
        started = now
    }
}
