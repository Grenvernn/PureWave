package com.zenn889.putar.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.util.Size
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.zenn889.putar.data.LyricsLoader
import com.zenn889.putar.data.VideoItem
import com.zenn889.putar.data.VideoPosStore
import com.zenn889.putar.ui.theme.FaintInk
import com.zenn889.putar.ui.theme.Ink
import com.zenn889.putar.ui.theme.Motion
import com.zenn889.putar.ui.theme.MutedInk
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.ui.theme.pressScale
import com.zenn889.putar.ui.theme.rememberIsLowRamDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/** Status pemutaran video (dipakai untuk PiP saat user tekan Home). */
object VideoPlayback {
    @Volatile var active: Boolean = false
    @Volatile var playing: Boolean = false
    @Volatile var aspect: Float = 16f / 9f
    @Volatile var subtitlePickerOpen: Boolean = false

    /** true selama jendela Activity berada di mode Picture-in-Picture. */
    val inPip = mutableStateOf(false)
}

/**
 * Parameter Picture-in-Picture standar: rasio mengikuti video, dan di
 * Android 12+ transisi dimatikan supaya gambar tidak melar saat mengecil.
 * Pemanggil wajib sudah menjaga versi (PiP baru ada sejak Android 8/O).
 */
@RequiresApi(Build.VERSION_CODES.O)
fun pipParams(aspect: Float): PictureInPictureParams {
    val safe = if (aspect in 0.2f..5f) aspect else 16f / 9f
    val ratio = if (safe >= 1f) Rational((safe * 100).toInt(), 100)
    else Rational(100, (100 / safe).toInt())
    val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setAutoEnterEnabled(false)
        builder.setSeamlessResizeEnabled(false)
    }
    return builder.build()
}

/* ---------- mode tampilan video ---------- */

/**
 * Tiga mode tampilan. [label] yang tampil di tombol, [resize] mode ExoPlayer,
 * [desc] sebutan untuk pembaca layar sekaligus penjelasan singkat:
 * "Fit" = seluruh gambar terlihat (sisa layar jadi bar hitam),
 * "Isi" = memenuhi layar, tapi gambar bisa melar,
 * "Zoom" = memenuhi layar dengan memotong tepi (tidak melar).
 */
internal data class FitMode(val label: String, val resize: Int, val desc: String)

/** Urutan putaran tombol tampilan: Fit → Isi → Zoom → Fit. */
internal val FIT_MODES = listOf(
    FitMode("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT, "utuh, sisa layar hitam"),
    FitMode("Isi", AspectRatioFrameLayout.RESIZE_MODE_FILL, "isi, gambar bisa melar"),
    FitMode("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM, "zoom, tepi terpotong")
)

/* ---------- kecerahan layar ---------- */

/** Kecerahan layar yang sedang berlaku (0..1) — titik awal saat mulai menggeser. */
private fun systemBrightness(context: Context): Float = runCatching {
    android.provider.Settings.System.getInt(
        context.contentResolver,
        android.provider.Settings.System.SCREEN_BRIGHTNESS
    ) / 255f
}.getOrDefault(0.5f).coerceIn(0.05f, 1f)

/**
 * Kecerahan setelah menggeser sejauh [dyPx] piksel. Geser ke atas (dy negatif)
 * = lebih terang, sesuai kebiasaan pemutar video. 700 px kira-kira mewakili
 * seluruh rentang layar, dan hasilnya selalu dijepit ke 2%–100%.
 */
internal fun brightnessAfterDrag(base: Float, dyPx: Float): Float =
    (base - dyPx / 700f).coerceIn(0.02f, 1f)

/**
 * V7: apakah hitung mundur lanjut-otomatis boleh berjalan? Hanya kalau video
 * benar-benar habis, masih ada video berikutnya, dan user belum menekan
 * "Batal" untuk video ini.
 */
internal fun shouldAutoNext(ended: Boolean, hasNext: Boolean, cancelled: Boolean): Boolean =
    ended && hasNext && !cancelled

/**
 * Ubah kecerahan jendela layar pemutar. Hanya berlaku untuk jendela Activity
 * ini — tidak menyentuh setelan sistem, dan tidak butuh izin apa pun. Nilai
 * [WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE] mengembalikannya ke
 * kecerahan sistem (dipakai saat layar pemutar ditutup, supaya sisa aplikasi
 * tidak ikut meredup).
 */
private fun applyWindowBrightness(activity: Activity?, value: Float) {
    val act = activity ?: return
    runCatching {
        val attrs = act.window.attributes
        attrs.screenBrightness = value
        act.window.attributes = attrs
    }
}

/* ---------- cache thumbnail video (memori + disk) ---------- */

private val thumbCache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>): Boolean =
        size > 160
}

/**
 * Berkas miniatur di cacheDir (boleh dihapus sistem kapan saja). Kuncinya
 * menyertakan tanggal tambah video, jadi kalau file videonya berubah, miniatur
 * lamanya tidak dipakai lagi.
 */
private fun thumbFile(context: Context, item: VideoItem): File = File(
    File(context.cacheDir, "video-thumb").apply { mkdirs() },
    "v${item.mediaId}-${item.dateAddedMs}.jpg"
)

/**
 * Urutan berkas miniatur yang boleh dihapus: sisakan [keep] yang paling baru.
 * Dipisah begini supaya aturannya bisa diuji tanpa perangkat Android.
 */
internal fun thumbFilesToDelete(semua: List<Pair<String, Long>>, keep: Int = 200): List<String> =
    semua.sortedByDescending { it.second }.drop(keep).map { it.first }

/** Sisakan 200 miniatur terbaru supaya folder cache tidak membengkak. */
private fun rapikanThumb(context: Context) {
    runCatching {
        val semua = File(context.cacheDir, "video-thumb").listFiles() ?: return
        thumbFilesToDelete(semua.map { it.absolutePath to it.lastModified() })
            .forEach { File(it).delete() }
    }
}

private suspend fun loadVideoThumb(context: Context, item: VideoItem): Bitmap? =
    withContext(Dispatchers.IO) {
        val key = item.contentUri.toString()
        thumbCache[key]?.let { return@withContext it }

        // 1) dari disk — inilah yang membuat tab Video tidak lagi abu-abu
        //    setiap aplikasi dibuka
        val berkas = thumbFile(context, item)
        val dariDisk = if (berkas.isFile) {
            runCatching { BitmapFactory.decodeFile(berkas.absolutePath) }.getOrNull()
        } else null
        if (dariDisk != null) {
            thumbCache[key] = dariDisk
            return@withContext dariDisk
        }

        // 2) dari MediaStore, lalu simpan untuk pembukaan berikutnya
        val bmp = runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver.loadThumbnail(item.contentUri, Size(480, 270), null)
            } else {
                @Suppress("DEPRECATION")
                android.provider.MediaStore.Video.Thumbnails.getThumbnail(
                    context.contentResolver, item.mediaId,
                    android.provider.MediaStore.Video.Thumbnails.MINI_KIND, null
                )
            }
        }.getOrNull()
        if (bmp != null) {
            thumbCache[key] = bmp
            runCatching {
                FileOutputStream(berkas).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
            }
            rapikanThumb(context)
        }
        bmp
    }

/** Kerangka berkilau untuk miniatur yang belum termuat (U4) — pengganti kotak abu datar. */
@Composable
private fun ShimmerBox(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "kilau")
    val x by t.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing)),
        label = "kilau-x"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF1C1E24), Color(0xFF2C3039), Color(0xFF1C1E24)),
                start = Offset(x * 320f, 0f),
                end = Offset(x * 320f + 220f, 160f)
            )
        )
    )
}

/**
 * Kartu video untuk kisi (U6): miniatur besar (16:9), durasi di sudut, judul di
 * bawah. Menggantikan baris daftar lama supaya tab Video terasa seperti galeri.
 */
@Composable
fun VideoCard(item: VideoItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    var thumb by remember(item.contentUri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.contentUri) {
        thumb = loadVideoThumb(context, item)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xs, vertical = Space.xs)
            .clip(RoundedCornerShape(Radius.md))
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(Space.xs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(Radius.md))
                .background(Color(0xFF1C1E24))
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ShimmerBox(Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(Color(0x99000000), RoundedCornerShape(Radius.xs))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    fmtMs(item.durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
        Text(
            item.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Ink
        )
    }
}

private const val CHOSEN_SUBTITLE_ID = "purewave-local-subtitle"

private fun videoMediaItem(uri: Uri, subtitle: VideoSubtitle?, manual: Boolean): MediaItem {
    val builder = MediaItem.Builder().setUri(uri)
    if (subtitle != null) {
        val config = MediaItem.SubtitleConfiguration.Builder(subtitle.uri)
            .setLabel(subtitle.name)
            .setMimeType(subtitle.mimeType)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
        if (manual) config.setId(CHOSEN_SUBTITLE_ID)
        else config.setLanguage("id")
        builder.setSubtitleConfigurations(listOf(config.build()))
    }
    return builder.build()
}

private fun selectChosenSubtitle(player: ExoPlayer, tracks: Tracks, name: String) {
    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_TEXT) continue
        for (index in 0 until group.length) {
            val format = group.getTrackFormat(index)
            if (!group.isTrackSupported(index) || (format.id != CHOSEN_SUBTITLE_ID && format.label != name)) continue
            val override = TrackSelectionOverride(group.mediaTrackGroup, index)
            val parameters = player.trackSelectionParameters
            if (parameters.overrides[group.mediaTrackGroup] != override) {
                player.trackSelectionParameters = parameters.buildUpon().setOverrideForType(override).build()
            }
            return
        }
    }
}

/**
 * Pemutar video fullscreen (di window utama — siap Picture-in-Picture):
 * antrian prev/next, mundur/maju 10 dtk, subtitle .srt/.vtt otomatis,
 * resume posisi tonton, kontrol auto-hide.
 */
@Composable
fun VideoPlayerScreen(
    queue: List<VideoItem>,
    startIndex: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val safeStart = startIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    var idx by remember(safeStart) { mutableIntStateOf(safeStart) }
    val item = queue.getOrNull(idx) ?: return

    var exo by remember { mutableStateOf<ExoPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var dragMs by remember { mutableLongStateOf(-1L) }
    var controls by remember { mutableStateOf(true) }
    var seeking by remember { mutableStateOf(false) }
    var subsOn by remember { mutableStateOf(true) }
    var aspect by remember { mutableFloatStateOf(16f / 9f) }
    // Kecepatan putar: bertahan selama layar pemutar ini terbuka (termasuk saat
    // pindah ke video berikutnya), dan kembali ke 1x tiap layar dibuka ulang —
    // sama seperti pemutar musik yang menyimpan kecepatan selama sesi berjalan.
    var speed by remember { mutableFloatStateOf(1f) }
    /**
     * Mode tampilan video (0 Fit, 1 Isi, 2 Zoom). Ikut terbawa saat pindah
     * video, dan kembali Fit saat layar pemutar dibuka ulang.
     */
    var mode by remember { mutableIntStateOf(0) }
    /**
     * Kecerahan jendela saat menggeser atas-bawah. -1 = belum disentuh (ikut
     * kecerahan sistem). Hanya berlaku untuk jendela ini dan dikembalikan ke
     * bawaan sistem saat layar pemutar ditutup.
     */
    var brightness by remember { mutableFloatStateOf(-1f) }
    var brightHint by remember { mutableStateOf(false) }
    /** -1 = kilatan "mundur 10 detik", +1 = "maju 10 detik", 0 = tidak tampil. */
    var seekFlash by remember { mutableIntStateOf(0) }
    /** Sisa detik hitung mundur sebelum lanjut ke video berikutnya; 0 = tidak jalan. */
    var countdown by remember { mutableIntStateOf(0) }
    /** User menekan "Batal" pada hitung mundur — berlaku untuk video ini saja. */
    var autoNextOff by remember { mutableStateOf(false) }
    /** Kunci layar: semua sentuhan ditahan sampai dibuka. */
    var locked by remember { mutableStateOf(false) }
    val inPip by VideoPlayback.inPip
    val lowRam = rememberIsLowRamDevice()
    // U5: getaran halus pada aksi penting (geser kecerahan sengaja tidak
    // digetarkan supaya tidak berdebar terus saat jari menggeser)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var showTracks by remember(item.contentUri) { mutableStateOf(false) }
    var currentTracks by remember(item.contentUri) { mutableStateOf(Tracks.EMPTY) }
    var audioOverride by remember(item.contentUri) { mutableStateOf<TrackSelectionOverride?>(null) }
    val localSubtitles = remember(queue) { mutableStateMapOf<Uri, VideoSubtitle>() }
    var subtitleTarget by remember { mutableStateOf<Uri?>(null) }

    val automaticSubtitle = remember(item.contentUri) {
        LyricsLoader.subtitleFile(item.filePath)?.let { file ->
            subtitleMime(file.name)?.let { VideoSubtitle(Uri.fromFile(file), file.name, it) }
        }
    }
    val manualSubtitle = localSubtitles[item.contentUri]
    val subtitle = manualSubtitle ?: automaticSubtitle
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        VideoPlayback.subtitlePickerOpen = false
        val target = subtitleTarget ?: return@rememberLauncherForActivityResult
        if (uri == null) {
            subtitleTarget = null
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val selected = withContext(Dispatchers.IO) { readVideoSubtitle(context, uri) }
            subtitleTarget = null
            if (selected == null) {
                toast(context, "Pilih file subtitle SRT, VTT, atau TTML yang bisa dibaca")
            } else {
                localSubtitles[target] = selected
                subsOn = true
                showTracks = false
                controls = true
            }
        }
    }
    val resumeMs = remember(item.contentUri) {
        VideoPosStore.position(context, item.contentUri.toString())
    }

    DisposableEffect(item.contentUri) {
        VideoPlayback.active = true
        val player = ExoPlayer.Builder(context).build()
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
                localSubtitles[item.contentUri]?.let {
                    selectChosenSubtitle(player, tracks, it.name)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (localSubtitles.remove(item.contentUri) != null) {
                    toast(context, "Subtitle pilihan gagal dimuat. Subtitle otomatis dipakai")
                }
            }
        }
        player.apply {
            addListener(listener)
            setMediaItem(videoMediaItem(item.contentUri, subtitle, manualSubtitle != null), resumeMs)
            setPlaybackSpeed(speed)   // kecepatan ikut terbawa saat pindah video
            prepare()
            playWhenReady = true
        }
        exo = player
        onDispose {
            val pos = runCatching { player.currentPosition }.getOrDefault(0L)
            val dur = runCatching { player.duration }.getOrDefault(0L)
            if (dur > 0L && pos > dur - 5_000L) {
                VideoPosStore.clear(context, item.contentUri.toString())
            } else if (pos > 5_000L) {
                VideoPosStore.save(context, item.contentUri.toString(), pos)
            }
            player.removeListener(listener)
            player.release()
            exo = null
            VideoPlayback.active = false
            VideoPlayback.playing = false
        }
    }

    // kecerahan layar dikembalikan ke bawaan sistem begitu layar ini ditutup,
    // supaya tidak ikut meredupkan bagian aplikasi yang lain
    DisposableEffect(Unit) {
        onDispose {
            VideoPlayback.subtitlePickerOpen = false
            applyWindowBrightness(activity, WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        }
    }

    LaunchedEffect(exo, manualSubtitle) {
        val player = exo ?: return@LaunchedEffect
        val media = videoMediaItem(item.contentUri, subtitle, manualSubtitle != null)
        if (player.currentMediaItem?.localConfiguration != media.localConfiguration) {
            val position = player.currentPosition.coerceAtLeast(0L)
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
            player.setMediaItem(media, position)
            player.prepare()
        }
    }

    // V7: video habis & masih ada berikutnya → hitung mundur 5 detik lalu lanjut
    // sendiri. Jeda 300 ms di awal supaya perpindahan video (yang sesaat masih
    // terbaca "habis") tidak memicu hitung mundur palsu.
    val trackOptionsOpen = showTracks || subtitleTarget != null
    LaunchedEffect(ended, idx, autoNextOff, trackOptionsOpen) {
        if (shouldAutoNext(ended, idx < queue.size - 1, autoNextOff || trackOptionsOpen)) {
            delay(300)
            countdown = 5
            while (countdown > 0) {
                delay(1_000)
                countdown -= 1
            }
            if (idx < queue.size - 1) idx += 1
        } else {
            countdown = 0
        }
    }

    // Tombol/gestur "kembali" milik Android: tutup layar pemutar video, jangan
    // tutup aplikasinya. Sebelum ini tidak ada yang menangani, sehingga gestur
    // kembali dari tepi layar saat menonton langsung keluar dari aplikasi
    // (temuan dari HP user). Saat layar terkunci, kembali berarti membuka kunci
    // — supaya sentuhan tepi yang tidak sengaja tidak menutup video.
    BackHandler(enabled = !inPip) {
        if (locked) {
            locked = false
            controls = true
        } else onBack()
    }

    // penanda geser kecerahan & ketuk-dua-kali hilang sendiri
    LaunchedEffect(brightHint) {
        if (brightHint) {
            delay(900)
            brightHint = false
        }
    }

    LaunchedEffect(seekFlash) {
        if (seekFlash != 0) {
            delay(700)
            seekFlash = 0
        }
    }

    // perubahan kecepatan langsung berlaku pada pemutar yang sedang berjalan
    LaunchedEffect(speed) {
        exo?.setPlaybackSpeed(speed)
    }

    LaunchedEffect(exo) {
        var sinceSave = 0L
        while (true) {
            val p = exo ?: break
            playing = p.isPlaying
            VideoPlayback.playing = playing
            ended = p.playbackState == Player.STATE_ENDED
            positionMs = p.currentPosition.coerceAtLeast(0L)
            durationMs = p.duration.coerceAtLeast(0L)
            val vs = p.videoSize
            if (vs.height > 0) {
                aspect = vs.width.toFloat() / vs.height.toFloat()
                VideoPlayback.aspect = aspect
            }
            // jaga status PiP tetap akurat walau callback activity terlewat
            val pipNow = activity?.isInPictureInPictureMode == true
            if (VideoPlayback.inPip.value != pipNow) VideoPlayback.inPip.value = pipNow
            sinceSave += 400
            if (sinceSave >= 4_000L) {
                sinceSave = 0L
                if (!ended && positionMs > 5_000L) {
                    VideoPosStore.save(context, item.contentUri.toString(), positionMs)
                }
            }
            delay(400)
        }
    }

    LaunchedEffect(idx) {
        ended = false
        positionMs = 0L
        dragMs = -1L
        controls = true
        seeking = false
        countdown = 0
        autoNextOff = false      // "Batal" berlaku untuk satu video saja
    }

    // masuk PiP → semua kontrol disembunyikan; keluar PiP → muncul lagi
    LaunchedEffect(inPip) {
        controls = !inPip
    }

    LaunchedEffect(playing, controls, ended, seeking, trackOptionsOpen) {
        if (playing && controls && !ended && !seeking && !trackOptionsOpen) {
            delay(3200)
            if (playing && controls && !seeking) controls = false
        }
    }

    fun togglePlay() {
        val p = exo ?: return
        if (p.isPlaying) p.pause()
        else {
            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
            p.play()
        }
    }

    fun skipBy(secs: Int) {
        val p = exo ?: return
        val target = (p.currentPosition + secs * 1000L).coerceIn(0L, p.duration.coerceAtLeast(0L))
        p.seekTo(target)
    }

    fun enterPip() {
        val act = activity ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { act.enterPictureInPictureMode(pipParams(aspect)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1) video
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }.also { view ->
                    view.post { view.player = exo }
                }
            },
            update = { view ->
                if (view.player !== exo) view.player = exo
                // mode tampilan: Fit / Isi / Zoom (dipakai juga oleh jendela PiP)
                view.resizeMode = FIT_MODES[mode.coerceIn(0, FIT_MODES.size - 1)].resize
                view.subtitleView?.visibility = if (subsOn) android.view.View.VISIBLE
                else android.view.View.GONE
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2) penangkap ketukan & geser (tidak aktif selama PiP)
        if (!inPip && !locked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // geser atas-bawah = kecerahan layar
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                if (brightness < 0f) brightness = systemBrightness(context)
                                brightHint = true
                            },
                            onDragEnd = {},
                            onDragCancel = {}
                        ) { change, dy ->
                            change.consume()
                            val base = if (brightness < 0f) systemBrightness(context) else brightness
                            brightness = brightnessAfterDrag(base, dy)
                            applyWindowBrightness(activity, brightness)
                            brightHint = true
                        }
                    }
            ) {
                Row(Modifier.fillMaxSize()) {
                    // Sisi kiri & kanan: ketuk dua kali = mundur/maju 10 detik.
                    // Ketukan tunggal di sisi juga menampilkan/menyembunyikan
                    // kontrol, tapi tertunda sebentar karena aplikasi menunggu
                    // kemungkinan ketukan kedua — itulah harga ketuk-dua-kali.
                    // (Bagian tengah tidak menunggu, jadi terasa seketika.)
                    Box(
                        modifier = Modifier
                            .weight(0.7f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { controls = !controls },
                                    onDoubleTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        skipBy(-10)
                                        seekFlash = -1
                                    }
                                )
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.6f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { controls = !controls })
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.7f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { controls = !controls },
                                    onDoubleTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        skipBy(10)
                                        seekFlash = 1
                                    }
                                )
                            }
                    )
                }
            }
        }

        // penanda geser kecerahan — di bawah bar atas supaya tidak menutupinya
        if (brightHint && !inPip) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 96.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(Radius.sm))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.BrightnessHigh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${(brightness.coerceAtLeast(0f) * 100).roundToInt()}%",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // penanda ketuk-dua-kali: ikon + "10 detik" di sisi yang diketuk
        if (seekFlash != 0 && !inPip) {
            val back = seekFlash < 0
            Box(
                modifier = Modifier
                    .align(if (back) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 28.dp)
                    .background(Color(0x99000000), CircleShape)
                    .padding(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        if (back) Icons.Filled.FastRewind else Icons.Filled.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "10 detik",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (!inPip && !locked) {
            AnimatedVisibility(
                visible = controls || countdown > 0,
                enter = if (lowRam) EnterTransition.None else fadeIn(tween(Motion.quick)),
                exit = if (lowRam) ExitTransition.None else fadeOut(tween(Motion.quick)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(horizontal = Space.md, vertical = Space.sm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VideoTitleBar(
                        title = item.title,
                        index = idx,
                        total = queue.size,
                        onBack = onBack,
                        onLock = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            locked = true
                            controls = false
                        },
                        onPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ::enterPip else null
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (countdown > 0) {
                            VideoNextPrompt(
                                seconds = countdown,
                                onNext = { if (idx < queue.size - 1) idx++ },
                                onCancel = { autoNextOff = true }
                            )
                        }
                    }
                    VideoControlPanel(
                        durationMs = durationMs,
                        readPosition = { if (dragMs >= 0L) dragMs else positionMs },
                        onSeekChange = {
                            seeking = true
                            dragMs = it
                        },
                        onSeekFinished = {
                            if (dragMs >= 0L) {
                                exo?.seekTo(dragMs)
                                positionMs = dragMs
                            }
                            dragMs = -1L
                            seeking = false
                        },
                        speed = speed,
                        fit = FIT_MODES[mode],
                        subtitles = subsOn,
                        onSpeed = { speed = nextSpeed(speed) },
                        onFit = { mode = (mode + 1) % FIT_MODES.size },
                        onSubtitles = { subsOn = it },
                        onTracks = { showTracks = true }
                    ) {
                        VideoTransport(
                            playing = playing && !ended,
                            previousAvailable = queue.size > 1,
                            nextAvailable = idx < queue.size - 1,
                            onPrevious = { if (idx > 0) idx-- else exo?.seekTo(0L) },
                            onRewind = { skipBy(-10) },
                            onPlayPause = { togglePlay() },
                            onForward = { skipBy(10) },
                            onNext = { idx++ }
                        )
                    }
                }
            }
        }

        // Kunci layar — lapisan paling atas supaya semua sentuhan
        // tertahan; satu-satunya yang bisa disentuh adalah tombol buka kunci
        if (locked && !inPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 12.dp, top = 12.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(Color(0xCC000000))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            locked = false
                            controls = true
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Terkunci — ketuk untuk membuka",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
    if (showTracks && !inPip && !locked) {
        VideoTrackSheet(
            tracks = currentTracks,
            audioOverride = audioOverride,
            subtitle = subtitle,
            hasManualSubtitle = manualSubtitle != null,
            onSelectAudio = { choice ->
                val player = exo
                if (player != null) {
                    val builder = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    if (choice != null) builder.setOverrideForType(choice)
                    player.trackSelectionParameters = builder.build()
                    audioOverride = choice
                }
            },
            onPickSubtitle = {
                subtitleTarget = item.contentUri
                VideoPlayback.subtitlePickerOpen = true
                runCatching { subtitlePicker.launch(arrayOf("*/*")) }.onFailure {
                    subtitleTarget = null
                    VideoPlayback.subtitlePickerOpen = false
                    toast(context, "Pemilih file subtitle tidak bisa dibuka")
                }
            },
            onUseAutomaticSubtitle = {
                localSubtitles.remove(item.contentUri)
                subsOn = true
            },
            onDismiss = { showTracks = false }
        )
    }
}
