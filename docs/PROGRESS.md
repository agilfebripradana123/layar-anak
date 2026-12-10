# Progress Pengembangan — Layar Anak

## 1. Status Proyek & Ringkasan Fase 1
- **Status**: Implementasi **MVP Fase 1 (Eye Distance Guard)** beserta desain UI terbaru **Beranda & Batas Jarak (25–50 cm)** telah selesai dan siap masuk tahap verifikasi build serta pengujian perangkat.

## 2. Checklist Komponen Terpasang
- [x] `gradle/libs.versions.toml` & `app/build.gradle.kts` (CameraX, ML Kit Face Detection, Lifecycle Service, Firebase Auth opsional, ViewPager2, `compileSdk = 35`)
- [x] `app/src/main/AndroidManifest.xml` (Permissions `CAMERA`, `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`, serta registrasi `EyeGuardService`)
- [x] `app/src/main/res/values/strings.xml` & `colors.xml` (Token warna `#FAF8FF`, `#0037B0`, `#006C49`, `#6CF8BB`, `#C4C5D7`)
- [x] `app/src/main/res/layout/activity_onboarding.xml`, `item_onboarding.xml`, `OnboardingActivity.kt`, `OnboardingAdapter.kt`
- [x] `app/src/main/res/layout/activity_login.xml` & `LoginActivity.kt` (Firebase Email/Password Auth + Mode Demo)
- [x] `app/src/main/res/layout/activity_main.xml`, `res/menu/bottom_nav_menu.xml`, `MainActivity.kt` (Beranda & Batas Jarak `25–50 cm` dengan stepper `-`/`+`, preset chips `30/35/40 cm`, `MaterialSwitch`, dan 3-tab Bottom Navigation)
- [x] `app/src/main/res/layout/overlay_warning.xml` & `WarningOverlayManager.kt`
- [x] `app/src/main/java/com/diengcyber/layaranak/EyeGuardService.kt`
- [x] `app/src/main/java/com/diengcyber/layaranak/PrefsManager.kt`

## 3. Checklist Pengujian Sebelum & Sesudah Build
- [ ] Gradle Sync & Build APK Debug (`assembleDebug`) berjalan sukses tanpa error
- [ ] Uji alur awal `OnboardingActivity` $\rightarrow$ `MainActivity` (Mode Demo) dan akses opsional `LoginActivity` via tab **Akun**
- [ ] Uji urutan runtime permission (`POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, `CAMERA`) di Android 13/14/15
- [ ] Uji overlay hitam penuh muncul di atas aplikasi YouTube / game fullscreen saat wajah terlalu dekat, dan otomatis hilang saat wajah menjauh
- [ ] Uji proteksi PIN Orang Tua saat mematikan switch layanan, mengubah batas jarak (`-`/`+`/preset), atau membuka tab **Ubah PIN**
- [ ] Uji kestabilan baterai dan suhu perangkat selama 15 menit pemakaian aktif

## 4. Rencana Tahap Berikutnya (Fase 2)
- [ ] Kalibrasi jarak otomatis 30 cm berbasis kamera depan
- [ ] Peringatan suara / TTS ramah anak saat jarak terlalu dekat
- [ ] Auto-start layanan saat perangkat menyala (`BOOT_COMPLETED`)

## 5. Log Perubahan
- **2026-12-10**: Naikkan `versionCode` ke `5` (`versionName = "1.0.2"`) untuk rilis produksi Google Play Store.
- **2026-12-10**: Upgrade UI native XML dari desain Stitch: Material 3 interaction polish, spring tap feedback via DynamicAnimation, haptic bottom navigation, edge-to-edge insets, pulse status logo, dimmed distance card, serta PIN 4-kotak dengan auto-focus, backspace, validasi, dan shake error.
- **2026-12-10**: Mengubah halaman **Akun** (`LoginActivity` / `activity_login.xml`) menjadi tampilan informasi **Pengembangan Selanjutnya (Coming Soon)** serta menegaskan **PIN Default `1234`** pada `PrefsManager` dan dialog verifikasi PIN di `MainActivity`.
- **2026-12-10**: Perbaikan `applicationId` pada `app/build.gradle.kts` ke `com.diengcyber.layaranak`, memastikan APK dan merged manifest tidak lagi memakai ID lama.
- **2026-12-10**: Migrasi penuh namespace, package Kotlin, dan manifest ke `com.diengcyber.layaranak` (menghapus referensi package lama dan memperbaiki launch `OnboardingActivity`).
- **2026-12-10**: Pemasangan ikon peluncur resmi (`ic_launcher`, `ic_launcher_round`) dan logo header (`logo_layar_anak.png`) pada `activity_main.xml` & `activity_login.xml` dari aset `Image Asset`, serta pembersihan folder sementara `res/Image Asset`.
- **2026-12-09**: Rilis awal ke Google Play Store (`com.diengcyber.layaranak`, v1.0.1 / `versionCode 4`, `compileSdk = 36`, `targetSdk = 36`), penambahan halaman kebijakan privasi (`privacy-policy.html`), serta pengaktifan R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) untuk rilis berikutnya.
- **2026-12-04**: Sinkronisasi dokumentasi `README.md`, `agent.md`, dan `docs/PROGRESS.md` dengan desain **Beranda & Batas Jarak (25–50 cm)** dan arsitektur terkini.
- **2026-12-04**: Penerapan desain **Beranda & Batas Jarak** sesuai mockup HTML (`#FAF8FF` / `#0037B0` / `#006C49`), sticky top header dengan status pill, 3 kartu utama (`Tentang Aplikasi`, `Proteksi Layar Anak` dengan `MaterialSwitch`, `Batas Jarak Aman` berbasis sentimeter `25–50 cm` dengan stepper `-`/`+` & preset chips `30/35/40 cm`), serta 3-tab Bottom Navigation (`Proteksi`, `Ubah PIN`, `Akun`/`Keluar`).
- **2026-12-04**: Penambahan ikon vektor Material dan pembaruan **Material 3 `BottomNavigationView`**.
- **2026-12-04**: Perombakan UI/UX Material Design 3 berikon vektor di seluruh layar dan penghapusan placeholder logo sementara.
- **2026-12-04**: Ubah alur awal setelah `OnboardingActivity` langsung menuju `MainActivity` (Mode Demo) dan jadikan `google-services` opsional saat `google-services.json` belum ada.
- **2026-12-04**: Rebranding global dari "Jaga Anak" ke **Layar Anak**, penambahan `OnboardingActivity`, dan integrasi Firebase Authentication (Email & Password).
- **2026-12-04**: Perbaikan bug UX slider & sesi autentikasi PIN di `MainActivity` (`isParentAuthenticated` & `isDialogShowing`).
- **2026-12-04**: Inisialisasi arsitektur MVP Fase 1 "Layar Anak" (Eye Distance Guard) beserta dokumen standar `agent.md` dan `docs/PROGRESS.md`.
