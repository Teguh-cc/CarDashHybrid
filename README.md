# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v2)
- Fix `settings.gradle.kts` regex escape (`\.`)
- Fix string literal `\n` di `MainActivity.kt`
- Fix peta MapLibre reset berulang di `YT9216BJ` (`setStyle` hanya dipanggil saat tema berubah)
- **Ikon Panah Navigasi** pada peta yang otomatis berputar mengikuti arah (`bearing`) kendaraan
- **Panel Sync Waktu Lirik** (`-1s`, `-0.5s`, `Reset`, `+0.5s`, `+1s`) di Mode HP
- Auto-strip port (mis. `:8765`) di input IP Mode HP jika ikut terketik
- Padding atas `TurnByTurnCard` & `FloatingClockCard` agar tidak terpotong status bar bawaan head unit
- Suppress warning `compileSdk=35` di `gradle.properties`

## Build APK lewat GitHub Actions
1. Upload seluruh isi folder ini ke repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → klik **Run workflow** (atau otomatis saat `push`).
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
