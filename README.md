# CarDashHybrid (Dual-Mode Head Unit & Phone)

Aplikasi Android Kotlin **1 APK Dual-Mode** untuk mengubah Head Unit Android (`YT9216BJ` / Android 8.1+) menjadi dashboard ala Android Auto yang ringan tanpa Android Auto Wireless.

## Pembaruan Versi Ini (v7)
- **Peta Ringan Tanpa WebView (`NavMapRenderer.kt`):** HP merender peta OpenStreetMap (`480×420` PNG, tema gelap/terang, garis rute cyan, panah arah hijau berputar *heading-up*) lalu mengirimkannya ke Head Unit via WebSocket Wi-Fi lokal. Bebas error `ERR_UNKNOWN_URL_SCHEME`, bebas blokir login Google, dan jauh lebih enteng di RAM `YT9216BJ`.
- **Cache Tile Offline Otomatis:** Tile peta yang sudah pernah dimuat disimpan di disk HP (`filesDir/offline_tiles`) + RAM `LruCache`, jadi tetap tampil mulus saat lewat area sinyal lemah.
- **Pencarian Autocomplete & Rute Mobil Gratis (`OsmRouter.kt`):** Cari lokasi langsung dari **Mode HP** menggunakan Photon API (fallback Nominatim), lalu hitung rute mobil via Valhalla (fallback OSRM) tanpa API key berbayar dan tanpa library Gradle baru.
- **Shortcut Rumah, Kantor & Favorit (`SavedPlacesManager.kt`):** Pintasan 1-tap langsung di Mode HP.
- **Akurasi GPS Lebih Baik:** Mode HP mendengarkan `GPS_PROVIDER` sekaligus `NETWORK_PROVIDER` sebagai fallback saat sinyal satelit lemah.
- **Fix Sintaks v6:** Perbaikan `hideSystemBars()` di `MainActivity.kt` dan penghapusan regex WebView di `MapPanel.kt`.
- **Tanda Tangan Permanen (`app/debug.keystore`):** Sama persis dengan v5/v6, jadi APK v7 bisa langsung **menimpa versi sebelumnya** tanpa perlu uninstall.

## Build APK lewat GitHub Actions
1. Upload seluruh **isi** folder `CarDashHybrid` ini ke root repository GitHub (branch `main`).
2. Buka tab **Actions** → pilih **Build Android APK** → tunggu selesai.
3. Unduh artefak **`CarDashHybrid-debug-apk`** (`app-debug.apk`).
