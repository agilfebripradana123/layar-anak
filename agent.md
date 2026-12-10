# agent.md — Standar Pengembangan Aplikasi "Layar Anak"

## 1. Visi & Tujuan Aplikasi
- **Fokus Saat Ini (MVP Fase 1)**: **Eye Distance Guard** — layanan latar belakang (Foreground Service) yang memantau jarak wajah/mata anak ke layar HP menggunakan kamera depan dan menampilkan layar overlay hitam penuh saat jarak terlalu dekat.
- **Rencana Jangka Panjang**:
  - Pelacakan lokasi anak (GPS Tracking).
  - Pembatasan waktu layar (Screen Time Limit).
  - Kontrol & pemblokiran aplikasi anak.

## 2. Tech Stack & Arsitektur
- **Package**: `com.diengcyber.layaranak`
- **Bahasa**: Kotlin
- **UI & Palet Warna**: XML Layouts (`activity_main.xml`, `activity_onboarding.xml`, `activity_login.xml`, `overlay_warning.xml`) dengan Material Components (`MaterialCardView`, `MaterialSwitch`, `BottomNavigationView`):
  - Surface utama: `#FAF8FF` (`light_surface`)
  - Card container: `#FFFFFF` (`light_surface_container_lowest`) + border `1dp` `#C4C5D7` (`light_outline_variant`)
  - Primary: `#0037B0` (`light_primary`), Secondary: `#006C49` (`light_secondary`), Status aktif container: `#6CF8BB` (`light_secondary_container`)
- **SDK**: `minSdk = 26`, `compileSdk = 35`, `targetSdk = 34`
- **Alur Navigasi & Komponen Utama**:
  - `OnboardingActivity`: Halaman pengantar (`ViewPager2` 3 slide) yang langsung mengarahkan ke `MainActivity` (Mode Demo langsung) setelah selesai atau jika `isOnboardingCompleted == true`.
  - `MainActivity`: Beranda Proteksi dengan `MaterialSwitch`, kontrol jarak berbasis sentimeter (`25–50 cm`, default `35 cm`) via `PrefsManager.setDistanceCm()` (terkonversi ke threshold rasio wajah ML Kit), serta `BottomNavigationView` 3 tab (**Proteksi**, **Ubah PIN**, **Akun / Keluar**).
  - `LoginActivity`: Gerbang autentikasi akun orang tua opsional menggunakan Firebase Authentication (Email & Password, Register, Lupa Password) yang diakses melalui tab ke-3 (`Akun / Keluar`).
  - `EyeGuardService` (`LifecycleService`): Foreground Service (`foregroundServiceType="camera"`) yang menjalankan CameraX + ML Kit.
  - `WarningOverlayManager`: Pengelola `WindowManager` overlay (`TYPE_APPLICATION_OVERLAY`).
  - `PrefsManager`: Penyimpanan lokal `SharedPreferences` (`jaga_anak_prefs`) untuk PIN, `distance_cm`, threshold jarak, status layanan, dan flag onboarding.
- **Library Utama**:
  - CameraX: `androidx.camera:camera-core`, `camera-camera2`, `camera-lifecycle`
  - ML Kit Face Detection: `com.google.mlkit:face-detection` (`LANDMARK_MODE_ALL`)
  - Lifecycle Service: `androidx.lifecycle:lifecycle-service`
  - Firebase Authentication: `com.google.firebase:firebase-auth` (via `firebase-bom`)
  - ViewPager2: `androidx.viewpager2:viewpager2`

## 3. Aturan Wajib (Strict Constraints) untuk AI Agent
1. **Kepatuhan Android 14/15+**:
   - Wajib mempertahankan `android:foregroundServiceType="camera"` pada `EyeGuardService` di `AndroidManifest.xml` dan `ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA` saat `startForeground()`.
   - Wajib menjaga alur runtime permission: `CAMERA`, `POST_NOTIFICATIONS` (Android 13+), dan `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` (`SYSTEM_ALERT_WINDOW`).
2. **Optimasi Baterai & Termal**:
   - Wajib mempertahankan throttling `ImageAnalysis` (1 frame per `1000ms` / `ANALYSIS_INTERVAL_MS = 1000L`).
   - Wajib menggunakan `ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST`.
   - Wajib menutup `imageProxy.close()` di `addOnCompleteListener` (atau blok `finally`) pada setiap frame agar tidak terjadi memory leak atau freeze kamera.
3. **Pencegahan Memory Leak**:
   - Wajib melepas view `WindowManager` (`overlayManager.release()`), `cameraProvider?.unbindAll()`, `faceDetector.close()`, dan `cameraExecutor.shutdown()` pada `onDestroy()` di `EyeGuardService`.
4. **Anti-False Alarm**:
   - Wajib mempertahankan konfirmasi deteksi berturut-turut (`CONSECUTIVE_DETECTIONS_REQUIRED = 2`) sebelum memunculkan overlay hitam.
5. **Keamanan & Kontrol Jarak**:
   - Wajib mempertahankan proteksi PIN Orang Tua (`PrefsManager`) sebelum mematikan layanan atau mengubah sensitivitas jarak saat layanan aktif.
   - Wajib mempertahankan kontrol jarak berbasis sentimeter (`25–50 cm`, stepper `-`/`+` & preset chips `30/35/40 cm`) melalui `PrefsManager.setDistanceCm()`. Dilarang mengembalikan kontrol jarak ke *continuous slider* yang memicu spam dialog PIN.
6. **Wajib Auto Commit & Push di Akhir Setiap Sesi**:
   - Setiap kali AI Agent menyelesaikan tugas/perubahan dalam satu sesi (setelah kode terverifikasi dan `./docs/PROGRESS.md` diperbarui), agen **WAJIB** menjalankan `git add .`, `git commit -m "<pesan commit deskriptif sesuai Conventional Commits>"`, dan `git push origin main` ke `https://github.com/agilfebripradana123/layar-anak.git` tanpa perlu menunggu perintah ulang dari pengguna.
   - Pastikan tidak pernah meng-commit file sensitif atau hasil build (`local.properties`, `build/`, `.gradle/`, file keystore `.jks`/`.keystore`).

## 4. Roadmap Pengembangan
- **Fase 1 (MVP Eye Guard)**: Foreground Service kamera, deteksi jarak mata/wajah dengan ML Kit, overlay hitam penuh, slider sensitivitas, dan proteksi PIN Orang Tua.
- **Fase 2 (Penyempurnaan)**: Kalibrasi jarak otomatis 30 cm, peringatan suara/TTS ramah anak, dan auto-start layanan saat perangkat boot (`BOOT_COMPLETED`).
- **Fase 3 (Parental Control Lengkap)**: Pelacakan lokasi anak (GPS), pembatasan Screen Time harian, dan kontrol/kunci aplikasi.
