<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" height="96" alt="Ikon PureWave">
</p>

<h1 align="center">PureWave</h1>

<p align="center"><strong>Pemutar musik dan video offline untuk Android</strong></p>

<p align="center">
  <a href="https://github.com/zenn889/PureWave/releases/latest"><strong>Unduh APK terbaru</strong></a> ·
  <a href="INSTALL.md">Panduan instalasi</a> ·
  <a href="CHANGELOG.md">Riwayat perubahan</a>
</p>

PureWave memutar musik dan video dari penyimpanan perangkat. Kelola pustaka, favorit, dan playlist dalam satu aplikasi Android tanpa akun, iklan, atau izin internet. Pencarian terjemahan lirik tersedia melalui browser.

## Fitur utama

| Fitur | Yang bisa kamu lakukan |
| --- | --- |
| Pustaka | Jelajahi lagu, album, artis, dan folder. Cari lintas metadata, pilih urutan, atau putar koleksi secara acak. |
| Musik | Lanjutkan lagu dan antrean terakhir, geser progres, maju atau mundur 10 detik, atur kecepatan 0,5×–2×, dan pakai sleep timer. |
| Lirik | Baca lirik tersinkron dari file `.lrc` atau lirik tertanam di MP3. Cari terjemahan lewat Google atau DuckDuckGo. |
| Koleksi | Simpan favorit, susun antrean dan playlist, impor M3U/M3U8, ekspor M3U8, serta cadangkan koleksi, tema, equalizer, dan sesi musik ke JSON. |
| Audio | Atur equalizer lima pita dan Bass Boost. Aktifkan normalisasi volume untuk lagu bertag ReplayGain. |
| Video | Pilih trek audio dan subtitle SRT/VTT/TTML, atur Fit/Isi/Zoom atau kecepatan, gunakan gestur dan kunci layar, serta buka Picture-in-Picture pada perangkat yang mendukungnya. |
| Tampilan | Pilih tema terang, gelap, atau OLED dan sesuaikan aksen. Kontrol musik tersedia di mini player, widget, notifikasi, dan layar kunci. |

## Instal di Android

PureWave mendukung **Android 7.0 (API 24) ke atas**.

1. Buka bagian **Assets** dan unduh `purewave-vX.Y.Z.apk`. [GitHub Releases](https://github.com/zenn889/PureWave/releases/latest)
2. Buka APK dari unduhan, lalu ikuti langkah pemasangan Android. [Panduan instalasi](INSTALL.md#langkah)
3. Buka PureWave dan izinkan akses ke media yang ingin kamu putar.

Pengguna versi v2.7.0–v2.15.0 perlu mencadangkan data sebelum migrasi karena sertifikat rilis berubah di v2.16.0. [Panduan pindah versi](INSTALL.md#pindah-dari-versi-lama)

Buka **Setelan → Info aplikasi → Cek pembaruan** untuk melihat rilis terbaru melalui browser.

## Pengembangan

PureWave dibangun dengan **Kotlin**, **Jetpack Compose**, dan **Media3/ExoPlayer**. Siapkan JDK 17 atau yang lebih baru dan Android SDK 36. Jalankan perintah berikut dari direktori utama repo.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions menjalankan unit test dan build debug pada pull request dan push ke `main`. [Alur CI](.github/workflows/ci.yml)

Peta kode, tema, dan alur build rilis tersedia di [dokumentasi arsitektur](docs/ARCHITECTURE.md).

## Lisensi

Kode sumber PureWave tersedia di bawah lisensi **MIT**. Hak cipta © 2026 zenn889. [Teks lisensi](LICENSE)
