# CarDashHybrid (Dual-Mode Head Unit & Phone) — v7.2

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk Head Unit Android (`YT9216BJ` / Android 8.1+).

## Pembaruan v7.2 (`versionName = 1.6.2`, `versionCode = 9`)
- **Fix Compile Error `NavMapRenderer.kt`:** Menghilangkan bentrok nama parameter `style` dengan `Paint.style`.
- **CARTO API Key di Mode HP saja:** Input opsional API key tersedia di Mode HP; jika kosong atau CartoDB mengembalikan 401/403, otomatis *fallback* ke **OSM Standard** (dengan filter gelap otomatis untuk Dark Mode).
- **Geser Peta (Pan) di Head Unit + Tombol Pusatkan:** Layar peta Head Unit kini bisa digeser untuk melihat area sekitar jalur, lengkap dengan tombol **Pusatkan**.
- **Auto-Reroute Otomatis:** Jika mobil melenceng > 75 meter dari garis rute selama ≥ 6 detik, Mode HP otomatis menghitung ulang rute baru ke tujuan.
- **Notifikasi WhatsApp Terpisah per Pesan:** Menggunakan `EXTRA_MESSAGES` dan antrean kartu terpisah (maks. 3 kartu, bisa di-tap untuk menutup).
- **Panel Musik Lebih Jelas:** Cover lagu (`64dp`), judul (`20sp`), artis (`15sp`), dan durasi (`13sp`) diperbesar agar nyaman dibaca saat menyetir.
- **Jam Gaya Lockscreen iOS Terbaru:** Angka besar, tebal, dan bersih dengan tampilan mengambang ringan.
- **Indikator Dock Bawah:** Ikon Bluetooth ikut hijau saat `HP OK` terhubung, ditambah keterangan versi `v1.6.2` di pojok kanan bawah.
