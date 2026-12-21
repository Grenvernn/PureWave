package com.zenn889.putar.ui

import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zenn889.putar.data.importWallpaper
import com.zenn889.putar.ui.theme.themePrefs
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class Appearance(
    val tint: Boolean,
    val vinyl: Boolean,
    val wallpaper: String?,
    val opacity: Float
)

@Composable
internal fun rememberAppearance(): Appearance {
    val prefs = themePrefs(LocalContext.current)
    fun read() = Appearance(
        prefs.getBoolean("visual_tint", true),
        prefs.getBoolean("visual_vinyl", false),
        prefs.getString("visual_wallpaper", null),
        prefs.getFloat("visual_opacity", 0.24f)
    )
    var state by remember(prefs) { mutableStateOf(read()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("visual_")) state = read()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

@Composable
internal fun AppearanceControls() {
    val context = LocalContext.current
    val prefs = themePrefs(context)
    val style = rememberAppearance()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    fun changePhoto(file: File?) {
        prefs.edit().putString("visual_wallpaper", file?.absolutePath).apply()
        style.wallpaper?.let { File(it).delete() }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                changePhoto(importWallpaper(context, uri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(context, "Foto tidak dapat dibuka")
            } finally {
                busy = false
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Latar mengikuti warna sampul", Modifier.weight(1f))
        Switch(style.tint, { prefs.edit().putBoolean("visual_tint", it).apply() })
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Piringan vinil", Modifier.weight(1f))
        Switch(style.vinyl, { prefs.edit().putBoolean("visual_vinyl", it).apply() })
    }
    Row {
        TextButton(onClick = { picker.launch("image/*") }, enabled = !busy) {
            Text(if (style.wallpaper == null) "Pilih foto latar" else "Ganti foto latar")
        }
        if (style.wallpaper != null) {
            TextButton(onClick = { changePhoto(null) }, enabled = !busy) { Text("Hapus latar") }
        }
    }
    if (style.wallpaper != null) {
        var level by remember { mutableStateOf(style.opacity) }
        Text("Opasitas foto · " + (level * 100).toInt() + "%")
        Slider(value = level, onValueChange = { level = it }, valueRange = 0f..0.45f,
            onValueChangeFinished = { prefs.edit().putFloat("visual_opacity", level).apply() })
    }
}

@Composable
internal fun LibraryBackdrop(artwork: Uri?, modifier: Modifier) {
    val style = rememberAppearance()
    val colors = MaterialTheme.colorScheme
    val tint = if (style.tint) rememberArtColor(artwork) else null
    Box(modifier.background(colors.background)) {
        style.wallpaper?.let { path ->
            AsyncImage(model = File(path), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(), alpha = style.opacity)
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            (tint ?: colors.primary).copy(alpha = if (tint == null) 0.09f else 0.27f),
            Color.Transparent, (tint ?: Color.Transparent).copy(alpha = if (tint == null) 0f else 0.1f)
        ))))
    }
}

@Composable
internal fun VinylArt(uri: Uri?, title: String, size: Dp, playing: Boolean) {
    val resolver = LocalContext.current.contentResolver
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing && android.provider.Settings.Global.getFloat(
                resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) > 0f) {
            while (true) {
                val remaining = 360f - rotation.value
                rotation.animateTo(360f, tween((remaining * 50).toInt(), easing = LinearEasing))
                rotation.snapTo(0f)
                // Yield even when system animations have zero duration.
                withFrameNanos { }
            }
        }
    }
    Box(Modifier.size(size).graphicsLayer { rotationZ = rotation.value }
        .background(Brush.sweepGradient(listOf(Color.Black, Color(0xFF414650), Color.Black,
            Color(0xFF333843), Color.Black)), CircleShape), contentAlignment = Alignment.Center) {
        AlbumArt(uri, size = size * 0.72f, shape = CircleShape, seed = title)
        Box(Modifier.size(12.dp).background(Color.Black, CircleShape))
    }
}
