# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v4)
- **Fix OutOfMemoryError di GitHub Actions:** `gradle.properties` diperbaiki menjadi `org.gradle.jvmargs=-Xmx4096m` dan `org.gradle.workers.max=2`.
- **Input CARTO API Key di Pengaturan Head Unit:** Kolom teks untuk memasukkan/mengubah CARTO API Key (disimpan di `AppPrefs`), otomatis dipakai untuk **Raster Tile** maupun **Vector Style**.
- **Pilihan Gaya Peta Voyager / Dark / Light:** Tiga pilihan gaya peta CARTO (`voyager`, `dark_all` / `dark-matter`, `light_all` / `positron`) yang bisa dipilih langsung dari **Pengaturan Head Unit**.
- Semua fitur v3 tetap ada: Filter kamera GPS, tombol **Re-center** ala Google Maps, **North-Up / Ikut Arah**, ikon panah navigasi, sync waktu lirik, dan auto-sync musik saat `onOpen`.

## Build APK lewat GitHub Actions
1. Upload seluruh isi folder ini ke repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → klik **Run workflow** (atau otomatis saat `push`).
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
