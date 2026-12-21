package com.zenn889.putar.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.zenn889.putar.AudioFx
import com.zenn889.putar.R
import com.zenn889.putar.data.BackupData
import com.zenn889.putar.ui.theme.Radius
import com.zenn889.putar.ui.theme.Space
import com.zenn889.putar.versionName

private val MIT_LICENSE_TEXT = """
    MIT License

    Copyright (c) 2026 zenn889

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.
""".trimIndent()

private const val LATEST_RELEASE = "https://github.com/zenn889/PureWave/releases/latest"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    onEqualizer: () -> Unit,
    onSleep: () -> Unit,
    onPlaylists: () -> Unit,
    onOpenFilters: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onStats: () -> Unit,
    onWrapped: () -> Unit,
    volumeNorm: Boolean,
    onToggleVolumeNorm: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var showLicense by rememberSaveable { mutableStateOf(false) }

    when {
        showLicense -> AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("Lisensi MIT") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(MIT_LICENSE_TEXT, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showLicense = false }) { Text("Kembali") } }
        )
        showAbout -> AppInfoSheet(
            onLicense = { showLicense = true },
            onDismiss = { showAbout = false }
        )
        showTheme -> ThemeSheet(onDismiss = { showTheme = false })
        else -> ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.lg).padding(bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.lg)
            ) {
                Text("Setelan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                SettingsGroup("Audio") {
                    SettingsRow(
                        Icons.Filled.Equalizer, "Equalizer & Bass",
                        if (AudioFx.available && AudioFx.currentSession() > 0) "Terhubung ke sesi audio" else "5 pita, preset, dan Bass Boost",
                        onEqualizer
                    )
                    SettingsToggleRow(
                        Icons.AutoMirrored.Filled.VolumeUp, "Normalisasi volume",
                        "Ikuti tag ReplayGain di file lagu", volumeNorm, onToggleVolumeNorm
                    )
                    SettingsRow(Icons.Filled.Timer, "Sleep timer", "Jadwalkan pemutaran berhenti", onSleep)
                }
                SettingsGroup("Pustaka & tampilan") {
                    SettingsRow(Icons.Filled.Palette, "Tema", themeSummary(context)) { showTheme = true }
                    SettingsRow(Icons.Filled.FilterAlt, "Filter pustaka", "Lagu pendek, nada dering, duplikat", onOpenFilters)
                    SettingsRow(Icons.AutoMirrored.Filled.PlaylistPlay, "Playlist", "Kelola daftar putar", onPlaylists)
                    SettingsRow(Icons.Filled.Assessment, "PureWave Wrapped", "Rekap bulanan dan tahunan", onWrapped)
                    SettingsRow(Icons.Filled.Assessment, "Statistik mendengar", "Jumlah putar dan waktu mendengar", onStats)
                }
                SettingsGroup("Data") {
                    SettingsRow(Icons.Filled.Backup, "Cadangkan data", "Koleksi, tema, equalizer, dan antrean", onBackup)
                    SettingsRow(Icons.Filled.Restore, "Pulihkan data", "Pilih file JSON cadangan PureWave", onRestore)
                }
                SettingsGroup("Tentang") {
                    SettingsRow(Icons.Filled.Info, "Info aplikasi", "Versi ${context.versionName()} · Pembaruan dan lisensi") {
                        showAbout = true
                    }
                }
                Text(
                    "Log dukungan: Android/data/com.zenn889.putar/files/eq.log dan crash.txt",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppInfoSheet(onLicense: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val version = remember(context) { context.versionName() }
    val code = remember(context) {
        runCatching {
            PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        }.getOrNull()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = Space.lg).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            Text("Info aplikasi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(Radius.xl),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
            ) {
                Row(
                    Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(colors.primary.copy(alpha = 0.18f), Color.Transparent))
                    ).padding(Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(Radius.md), color = Color(0xFF252132)) {
                        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(68.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text("PureWave", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Pemutar musik dan video offline", color = colors.onSurfaceVariant)
                        Text(
                            if (code != null) "Versi $version · Build $code" else "Versi $version",
                            color = colors.primary, style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            SettingsGroup("Yang baru di versi $version") {
                Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text("Kartu beranda mengikuti lagu dan posisi pemutar. Ketuk untuk menjeda atau melanjutkan.")
                    Text("Gelombang progres bergerak selama musik diputar.")
                }
            }
            Button(
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LATEST_RELEASE)))
                    } catch (_: ActivityNotFoundException) {
                        toast(context, "Browser tidak tersedia untuk membuka GitHub Releases")
                    } catch (_: SecurityException) {
                        toast(context, "GitHub Releases tidak bisa dibuka")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text("Cek pembaruan")
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Buka GitHub di browser", modifier = Modifier.size(18.dp))
                }
            }
            TextButton(onClick = onLicense) { Text("Lisensi MIT · © 2026 zenn889") }
        }
    }
}

@Composable
internal fun RestoreBackupDialog(backup: BackupData, onDismiss: () -> Unit, onRestore: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pulihkan cadangan?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text("${backup.favorites.size} favorit · ${backup.playlists.size} playlist")
                if (backup.theme != null) Text("Tema dan equalizer dari cadangan akan diterapkan.")
                backup.session?.let { Text("Antrean ${it.uris.size} lagu dan posisi pemutaran akan dipulihkan dari pustaka perangkat.") }
                Text("Favorit dan playlist saat ini akan diganti.")
            }
        },
        confirmButton = { Button(onClick = onRestore) { Text("Pulihkan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius.lg),
            color = colors.surfaceVariant.copy(alpha = 0.36f),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.50f))
        ) {
            Column(Modifier.padding(Space.xs)) { content() }
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(Radius.md), color = Color.Transparent) {
        SettingsRowContent(icon, title, subtitle) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)) {
        SettingsRowContent(icon, title, subtitle) {
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun SettingsRowContent(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.sm, vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(Radius.sm), color = colors.primaryContainer) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(21.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        trailing()
    }
}
