# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v3)
- **Filter Kamera GPS:** Kamera hanya bergerak jika jarak berpindah > 5m atau arah berubah > 8° (mencegah label jalan berkedip saat mobil diam).
- **Mode Peta Ringan (Raster Tile):** Opsi toggle **Raster Tile (Ringan)** vs **Vektor** di Pengaturan Head Unit. Default Raster Tile CartoDB PNG agar ringan dan anti-blank di `YT9216BJ`.
- **Tombol Re-center ala Google Maps:** Muncul otomatis hanya saat peta digeser/di-zoom secara manual oleh pengguna. Ketuk untuk kembali mengikuti posisi mobil.
- **Fitur North-Up:** Toggle di Pengaturan Head Unit dan tombol cepat di layar peta untuk mengunci arah Utara selalu di atas (hanya panah mobil yang berputar mengikuti `bearing`).
- **Auto-Sync Musik Saat Terhubung:** `PhoneBridgeService` langsung mengirim ulang info lagu aktif (`mediaObserver?.emitCurrent()`) begitu WebSocket `onOpen`.

## Build APK lewat GitHub Actions
1. Upload seluruh isi folder ini ke repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → klik **Run workflow** (atau otomatis saat `push`).
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
