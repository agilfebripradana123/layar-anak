# Progress Pengembangan — Layar Anak

## 1. Status Proyek & Ringkasan Fase 1
- **Status**: Implementasi kode dasar **MVP Fase 1 (Eye Distance Guard)** telah selesai dibuat dan siap masuk tahap verifikasi build serta pengujian perangkat.

## 2. Checklist Komponen Terpasang
- [x] `gradle/libs.versions.toml` & `app/build.gradle.kts` (CameraX, ML Kit Face Detection, Lifecycle Service, `compileSdk = 35`)
- [x] `app/src/main/AndroidManifest.xml` (Permissions `CAMERA`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`, serta registrasi `EyeGuardService`)
- [x] `app/src/main/res/values/strings.xml` & `colors.xml`
- [x] `app/src/main/res/layout/activity_onboarding.xml`, `item_onboarding.xml`, `OnboardingActivity.kt`, `OnboardingAdapter.kt`
- [x] `app/src/main/res/layout/activity_login.xml` & `LoginActivity.kt` (Firebase Email/Password Auth)
- [x] `app/src/main/res/layout/activity_main.xml` & `app/src/main/java/com/mobilpro/layaranak/MainActivity.kt`
- [x] `app/src/main/res/layout/overlay_warning.xml`
- [x] `app/src/main/java/com/mobilpro/layaranak/WarningOverlayManager.kt`
- [x] `app/src/main/java/com/mobilpro/layaranak/EyeGuardService.kt`
- [x] `app/src/main/java/com/mobilpro/layaranak/PrefsManager.kt`

## 3. Checklist Pengujian Sebelum & Sesudah Build
- [ ] Gradle Sync & Build APK Debug (`assembleDebug`) berjalan sukses tanpa error
- [ ] Uji urutan runtime permission (`POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, `CAMERA`) di Android 13/14/15
- [ ] Uji overlay hitam penuh muncul di atas aplikasi YouTube / game fullscreen saat wajah terlalu dekat, dan otomatis hilang saat wajah menjauh
- [ ] Uji proteksi PIN Orang Tua saat mematikan layanan atau mengubah slider jarak
- [ ] Uji kestabilan baterai dan suhu perangkat selama 15 menit pemakaian aktif

## 4. Log Perubahan
- **2026-12-04**: Penerapan desain **Beranda & Batas Jarak** sesuai mockup HTML (`#FAF8FF` / `#0037B0` / `#006C49`), sticky top header dengan status pill, 3 kartu utama (`Tentang Aplikasi`, `Proteksi Layar Anak` dengan `MaterialSwitch`, `Batas Jarak Aman` berbasis sentimeter `25–50 cm` dengan stepper `-`/`+` & preset chips `30/35/40 cm`), serta 3-tab Bottom Navigation (`Proteksi`, `Ubah PIN`, `Akun`/`Keluar`).
- **2026-12-04**: Penambahan ikon vektor Material (`ic_menu_book`, `ic_account_circle`, `ic_logout`) dan pembaruan **Material 3 `BottomNavigationView`** (`bottom_nav_menu.xml`, `bottom_nav_item_color.xml`) di `activity_main.xml` & `MainActivity.kt` dengan sinkronisasi tab `Beranda` / `Panduan` / `Akun` (atau `Keluar` saat login).
- **2026-12-04**: Perombakan UI/UX Material Design 3 berikon vektor di seluruh layar (`MainActivity`, `OnboardingActivity`, `LoginActivity`, `overlay_warning.xml`), penghapusan placeholder logo sementara, penambahan Hero Status Card, Checklist Status Izin, serta palet warna ramah keluarga (`#F8FAFC` / `#0D9488`).
- **2026-12-04**: Ubah alur awal setelah `OnboardingActivity` langsung menuju `MainActivity` (mode demo langsung aktif); halaman `LoginActivity` diakses opsional melalui tombol **Akun** di navigasi bawah.
- **2026-12-04**: Jadikan plugin `com.google.gms.google-services` opsional di `app/build.gradle.kts` saat `google-services.json` belum ada, serta tambah fallback Mode Demo di `OnboardingActivity`, `LoginActivity`, dan `MainActivity` agar aplikasi bisa di-build dan dijalankan tanpa setup Firebase Console terlebih dahulu.
- **2026-12-04**: Pembaruan UI `activity_main.xml`, `colors.xml`, dan `MainActivity.kt` mengikuti desain referensi **Layar Anak** (palet `#FAF8FF` / `#0037B0` / `#006C49`, header status pill, card Tentang Aplikasi, stepper +/- & preset 30/35/40%, serta bottom navigation bar).
- **2026-12-04**: Rebranding global dari "Jaga Anak" ke **Layar Anak**, penambahan halaman pengantar `OnboardingActivity` (`ViewPager2`), integrasi **Firebase Authentication (Email & Password)** di `LoginActivity`, serta tombol Logout terproteksi PIN dan reset PIN via re-autentikasi Firebase di `MainActivity`.
- **2026-12-04**: Penambahan aturan wajib otomatisasi Git (`commit` & `push` ke `origin/main` di setiap akhir sesi) pada `./agent.md`.
- **2026-12-04**: Pembuatan `README.md` di root proyek dan persiapan publikasi ke repositori GitHub.
- **2026-12-04**: Perbaikan bug UX slider & sesi autentikasi PIN di `MainActivity` (tambah `isParentAuthenticated` yang di-reset di `onResume()`, pindahkan pengecekan PIN ke `Slider.OnSliderTouchListener.onStopTrackingTouch` dengan auto-revert ke `previousThresholdValue` jika dibatalkan, serta guard `isDialogShowing`).
- **2026-12-04**: Inisialisasi arsitektur MVP Fase 1 "Layar Anak" (Eye Distance Guard) beserta dokumen standar `agent.md` dan `docs/PROGRESS.md`.
