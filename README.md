# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v6)
- **Panel Peta Google Maps (WebView):** Menggantikan `osmdroid` dengan Google Maps Web (`https://www.google.com/maps`) yang menyatu langsung di panel kiri dashboard.
- **Cari & Kirim Tujuan dari HP:** Bisa mengetik alamat/tempat langsung dari **Mode HP**, atau tekan **Bagikan (Share) → CarDash Hybrid** langsung dari aplikasi Google Maps di HP.
- **Perbaikan Panel Bawah Stabil:** Indikator status `HP OK` / `Standby` diberi lebar tetap (`72.dp`) + jeda koneksi 3,5 detik sehingga ikon di bottom bar tidak lagi bergeser saat HP mengirim sinyal di latar belakang.
- **Ukuran Font Lirik Diperbesar:** Lirik aktif menjadi `25.sp` dan baris sebelum/sesudah menjadi `16.sp` agar lebih mudah dibaca saat berkendara.
- **Tanda Tangan Permanen (`app/debug.keystore`):** Sama persis dengan v5, jadi APK v6 bisa langsung **update/menimpa v5** tanpa perlu uninstall.

## Build APK lewat GitHub Actions
1. Upload seluruh **isi** folder `CarDashHybrid` ini ke root repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → tunggu selesai.
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
