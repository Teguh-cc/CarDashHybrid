# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v5)
- **Mesin Peta Pindah ke `osmdroid` 6.1.20 (Native 2D Canvas):** Tidak lagi memakai OpenGL ES 3.0 sehingga anti-blank putih di `YT9216BJ` (`AC8227L`, Android 8.1).
- **Tetap Mendukung CARTO API Key & Gaya Voyager / Dark / Light:** Cukup tempel API key sekali di menu **Pengaturan Head Unit**.
- **Shortcut Launcher di Bottom Bar:**
  - **Home:** Kembali ke dashboard utama.
  - **Maps:** Shortcut ke Google Maps / Waze.
  - **Music:** Shortcut ke Spotify / YouTube Music.
  - **Apps (App Drawer):** Grid daftar semua aplikasi yang terpasang di Head Unit.
  - **Car Settings:** Shortcut ke Pengaturan Android / Head Unit.
  - **Settings (Gerigi):** Pengaturan CarDash Hybrid (IP, QR, CARTO API Key, tema peta, tema UI, North-Up).
- **Tanda Tangan Permanen (`app/debug.keystore`):** Build berikutnya dari GitHub Actions bisa langsung **update/menimpa** APK lama tanpa perlu uninstall.

## Build APK lewat GitHub Actions
1. Upload seluruh **isi** folder `CarDashHybrid` ini ke root repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → tunggu selesai.
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
