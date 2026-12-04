# Jaga Anak (Layar Anak)

Aplikasi *Parental Control* native Android (`com.mobilpro.layaranak`) untuk melindungi kesehatan mata anak dengan mendeteksi jarak pandang wajah/mata ke layar secara *real-time* di latar belakang (*Foreground Service*) dan menampilkan peringatan *overlay* layar penuh saat terlalu dekat.

## Fitur Utama (MVP Fase 1)
- **Deteksi Jarak Wajah & Mata Offline**: Menggunakan **CameraX** dan **Google ML Kit Face Detection** (`LANDMARK_MODE_ALL`) secara lokal di perangkat.
- **Berjalan Persisten di Latar Belakang**: Menggunakan *Foreground Service* (`EyeGuardService`) sehingga tetap aktif meski anak membuka YouTube atau bermain game layar penuh.
- **Layar Peringatan Overlay Hitam Penuh**: Menggunakan `WindowManager` (`SYSTEM_ALERT_WINDOW`) yang otomatis muncul saat jarak terlalu dekat dan otomatis hilang saat HP dijauhkan.
- **Optimasi Baterai & Termal**: Throttling pemrosesan kamera (1 *frame* per detik / `1000ms`), strategi `STRATEGY_KEEP_ONLY_LATEST`, serta filter anti-*false alarm* (konfirmasi 2x deteksi berturut-turut).
- **Proteksi PIN Orang Tua**: Mengubah batas jarak aman saat layanan aktif atau mematikan perlindungan memerlukan verifikasi PIN Orang Tua (default: `1234`, tersimpan di `SharedPreferences`).

## Tech Stack & Persyaratan Sistem
- **Bahasa**: Kotlin
- **UI**: XML Layouts (`activity_main.xml`, `overlay_warning.xml`) + Material Components
- **SDK**: `minSdk = 26` (Android 8.0), `compileSdk = 35`, `targetSdk = 34`
- **Library Utama**:
  - CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`)
  - Google ML Kit Face Detection (`com.google.mlkit:face-detection`)
  - Lifecycle Service (`androidx.lifecycle:lifecycle-service`)

## Panduan Instalasi & Penggunaan
1. Buka proyek di **Android Studio** dan lakukan **Gradle Sync**.
2. Sambungkan perangkat Android fisik (kamera depan diperlukan; aktifkan **USB Debugging**), lalu klik **Run**.
3. Saat pertama kali menekan **Aktifkan Perlindungan**, berikan izin secara berurutan:
   1. **Notifikasi** (`POST_NOTIFICATIONS` pada Android 13+)
   2. **Tampilkan di atas aplikasi lain** (`Display over other apps` / `SYSTEM_ALERT_WINDOW`)
   3. **Kamera** (`CAMERA`)
4. Atur sensitivitas jarak aman menggunakan slider, lalu ubah PIN default (`1234`) melalui tombol **Ubah PIN Orang Tua**.

## Roadmap Pengembangan
- **Fase 1 (MVP Eye Guard)**: Foreground Service kamera, deteksi jarak mata/wajah dengan ML Kit, overlay hitam penuh, slider sensitivitas, dan proteksi PIN Orang Tua.
- **Fase 2 (Penyempurnaan)**: Kalibrasi jarak otomatis 30 cm, peringatan suara/TTS ramah anak, dan *auto-start* layanan saat perangkat menyala (`BOOT_COMPLETED`).
- **Fase 3 (Parental Control Lengkap)**: Pelacakan lokasi anak (GPS), pembatasan *Screen Time* harian, dan kontrol/kunci aplikasi.

## Referensi Dokumentasi
- Standar & Aturan Pengembangan: [`./agent.md`](./agent.md)
- Catatan Progres & Checklist Pengujian: [`./docs/PROGRESS.md`](./docs/PROGRESS.md)
