# CarDashHybrid (Dual-Mode Head Unit & Phone) — v7.1

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ringan ala Android Auto.

## Pembaruan v7.1 (`versionName = 1.6.1`)
- **Panah Lokasi Lebih Proporsional & Tile Cepat (`NavMapRenderer.kt`):** Ukuran panah & halo diperkecil ±45%, grid 3×3 (`-1..1`), timeout `2.5s`, dan kualitas JPEG `82` supaya nama jalan tetap tajam.
- **3 Gaya Peta OSM Gratis:** **Dark Matter** (tema gelap asli, teks putih tajam), **Voyager** (mirip Google Maps siang), dan **OSM Standard** — masing-masing punya cache disk terpisah.
- **Auto-Zoom Otomatis:** Level zoom menyesuaikan kecepatan mobil (`>70 km/j` -> zoom 15, `30–70` -> zoom 16, `<30` atau `<500 m` dari tujuan -> zoom 17) dengan toggle **Otomatis / Manual**.
- **Fix Cover Lagu Blank (`MediaObserver.kt`):** Saat lagu berganti dan cover menyusul belakangan, cover otomatis diambil ulang + fallback `DISPLAY_ICON`.
- **Pencarian Lebih Akurat (`OsmRouter.kt`):** Hasil Photon/Nominatim dinaikkan ke `limit=10` & diurutkan berdasarkan jarak terdekat dari GPS HP, plus dukungan **Share dari Google Maps** (`maps.app.goo.gl`) langsung dihitung menjadi rute mobil cyan.
- **Dock Bawah Lebih Aman:** Shortcut **Maps** dan **Musik** dihapus dari dock bawah supaya tidak sengaja kepencet pindah aplikasi.
- **Halaman Pengaturan Ala GoldenDash:** Baris kartu full-width dengan tombol pill bersegmen (`Tema Terang/Gelap/Otomatis 18.00–06.00`, `Gaya Peta`, `Auto-Zoom`, `Speedometer Tampilkan/Sembunyikan`, `Jadikan tampilan utama`, izin GPS/Notifikasi, IP/QR, dan versi aplikasi).
- **Tanda Tangan Permanen (`app/debug.keystore`):** Bisa langsung menimpa v5/v6/v7 tanpa uninstall.
