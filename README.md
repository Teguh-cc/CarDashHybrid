# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa memerlukan Android Auto Wireless:

- **Mode `HEAD_UNIT`**: Berjalan sebagai *Home Launcher* layar penuh dengan:
  - Panel Peta **MapLibre (OpenStreetMap)** di sisi kiri (60%)
  - **Kartu Turn-by-Turn** dari notifikasi Google Maps HP
  - **Floating Clock** besar ala iPhone (adaptif tema Dark/Light)
  - **Speedometer** lingkaran besar (`134dp`) dengan busur warna & ETA
  - **Panel Musik** di sisi kanan (40%) dengan *blurred cover art* (bitmap downscale ringan), lirik tersinkronisasi **LRCLIB** 3 baris, dan **Squiggly Progress Bar** ala Android Auto
  - **Banner Notifikasi WhatsApp** yang meluncur mulus di atas panel musik
  - WebSocket Server lokal (`ws://<IP_HU>:8765/ws`) + **QR Code IP**
- **Mode `PHONE`**: Berjalan sebagai *Foreground Service* + `NotificationListenerService` di HP (`Samsung Galaxy A34 5G`) untuk mengirim:
  - Koordinat GPS & kecepatan (`~1 Hz`)
  - Navigasi Google Maps *turn-by-turn*
  - Metadata lagu & *cover art* + menerima perintah *Prev / Play-Pause / Next*
  - Notifikasi WhatsApp masuk

## Build APK lewat GitHub Actions

1. Upload seluruh isi folder ini ke repository GitHub baru (branch `main`).
2. Buka tab **Actions** → pilih workflow **Build Android APK** → klik **Run workflow** (otomatis jalan juga setiap kali `push`).
3. Setelah hijau, unduh file **`CarDashHybrid-debug-apk`** (`app-debug.apk`).

## Cara Pakai

1. Nyalakan **Mobile Hotspot** di HP Samsung dan sambungkan Head Unit ke hotspot tersebut.
2. Install APK yang sama di **Head Unit** dan **HP Samsung**.
3. Di Head Unit, pilih **Mode Head Unit** → buka ikon **Settings** untuk melihat alamat IP / QR Code.
4. Di HP Samsung, pilih **Mode HP**, berikan izin **Lokasi** & **Akses Notifikasi**, masukkan IP Head Unit (mis. `192.168.43.100`), lalu tekan **Hubungkan**.
