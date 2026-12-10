<div align="center">

# 👁️ Layar Anak

**Aplikasi *Parental Control* native Android untuk menjaga kesehatan mata anak.**

Mendeteksi jarak pandang wajah & mata ke layar secara *real-time* di latar belakang,
lalu menampilkan peringatan layar penuh saat anak terlalu dekat — bahkan saat menonton YouTube
atau bermain *game*.

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![CameraX](https://img.shields.io/badge/CameraX-1.4.1-4285F4?logo=android&logoColor=white)](https://developer.android.com/media/camera/camerax)
[![ML Kit](https://img.shields.io/badge/ML%20Kit-Face%20Detection-FF6F00?logo=google&logoColor=white)](https://developers.google.com/ml-kit/vision/face-detection)
[![Package](https://img.shields.io/badge/package-com.diengcyber.layaranak-0A66C2)](#)

</div>

---

> **Kenapa Layar Anak?**
> Anak sering menempelkan wajah ke layar tanpa sadar. Paparan jarak dekat dalam waktu lama
> meningkatkan risiko mata lelah (*digital eye strain*) dan miopia pada anak.
> **Layar Anak** bertindak seperti "penjaga" yang mengingatkan anak untuk mundur — otomatis, ramah anak, dan tanpa perlu dipantau terus-menerus.

## 📑 Daftar Isi

- [Fitur Unggulan](#-fitur-unggulan)
- [Cara Kerja](#-cara-kerja)
- [Tech Stack](#-tech-stack)
- [Persyaratan Sistem](#-persyaratan-sistem)
- [Instalasi](#-instalasi)
- [Izin Aplikasi](#-izin-aplikasi)
- [Struktur Proyek](#-struktur-proyek)
- [Privasi](#-privasi)
- [Roadmap](#-roadmap)
- [Dokumentasi](#-dokumentasi)

---

## ✨ Fitur Unggulan

| | Fitur | Deskripsi |
|---|-------|-----------|
| 👁️ | **Beranda & Proteksi Real-Time** | Pemantauan jarak mata/wajah di latar belakang (*Foreground Service*) menggunakan **CameraX** + **Google ML Kit Face Detection** (`LANDMARK_MODE_ALL`), dengan indikator status aktif/nonaktif dan sakelar cepat (*MaterialSwitch*). |
| 📏 | **Pengaturan Batas Jarak Presisi (25–50 cm)** | Kontrol *stepper* (`-` / `+`) dan *preset chips* (`30 cm`, `35 cm`, `40 cm`) dengan indikator zona otomatis (*Jarak Minimal*, *Rekomendasi Ideal*, *Proteksi Ekstra*) yang terproteksi **PIN Orang Tua**. |
| 🖤 | **Overlay Layar Penuh** | Peringatan hitam pekat (`SYSTEM_ALERT_WINDOW`) tampil di atas YouTube, game, dan aplikasi lain. Muncul saat terlalu dekat, hilang otomatis saat wajah dijauhkan. |
| 🔋 | **Hemat Baterai & Termal** | Throttling kamera **1 frame / detik**, strategi `STRATEGY_KEEP_ONLY_LATEST`, dan penutupan `ImageProxy` yang benar. HP tidak cepat panas. |
| 🎯 | **Anti False Alarm** | Butuh **2 deteksi berturut-turut** sebelum overlay ditampilkan, sehingga tidak berkedip saat anak sekadar lewat. |
| 🔐 | **Mode Demo Langsung & Akun Orang Tua Opsional** | Dapat langsung digunakan setelah *onboarding* tanpa wajib login, serta mendukung autentikasi **Firebase Email/Password** opsional untuk keamanan akun dan pemulihan PIN. |
| 🧭 | **Navigasi 3 Tab & Ubah PIN** | Menu bawah Material 3 dengan akses cepat ke **Proteksi**, **Ubah PIN**, dan **Akun / Keluar**. |

## ⚙️ Cara Kerja

```mermaid
flowchart LR
    A[Kamera Depan\nCameraX] --> B[ImageAnalysis\n1 frame / detik]
    B --> C[ML Kit\nFace Detection]
    C --> D{Jarak mata\n> batas aman?}
    D -- Ya (2x berturut) --> E[Overlay Hitam\nWindowManager]
    D -- Tidak --> F[Sembunyikan\nOverlay]
    E --> G[Anak menjauh]
    G --> F
```

1. **Kamera depan** menangkap frame, tetapi hanya **1 frame per detik** yang diproses.
2. **ML Kit** mendeteksi landmark mata kiri & kanan.
3. **Jarak Euclidean antarmata** dibandingkan dengan lebar frame, lalu dikonversi ke persentase.
4. Jika melewati ambang batas **selama 2 deteksi berturut-turut**, overlay hitam ditampilkan.
5. Saat wajah kembali ke jarak aman, overlay otomatis disembunyikan.

## 🧰 Tech Stack

| Kategori | Teknologi |
|----------|-----------|
| **Bahasa** | Kotlin |
| **UI** | XML Layouts + Material Components |
| **Kamera** | CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`) |
| **AI / Vision** | Google ML Kit Face Detection (`com.google.mlkit:face-detection`) |
| **Latar Belakang** | `LifecycleService` + Foreground Service (`foregroundServiceType="camera"`) |
| **Overlay** | `WindowManager` (`TYPE_APPLICATION_OVERLAY`) |
| **Penyimpanan** | `SharedPreferences` |

## 📱 Persyaratan Sistem

| Komponen | Nilai |
|----------|-------|
| **Min SDK** | 26 (Android 8.0 Oreo) |
| **Target SDK** | 34 |
| **Compile SDK** | 35 |
| **Perangkat** | Android fisik dengan **kamera depan** |
| **Android Studio** | Versi terbaru (AGP 8.7.3) |

## 🚀 Instalasi

```bash
# 1. Clone repositori
git clone https://github.com/agilfebripradana123/layar-anak.git
cd layar-anak

# 2. Buka di Android Studio, lalu lakukan Gradle Sync
```

Lalu:

1. Aktifkan **USB Debugging** di perangkat Android fisik.
2. Hubungkan perangkat via USB dan pilih perangkat di Android Studio.
3. Klik **Run ▶** (`Shift + F10`).
4. Lewati atau selesaikan halaman **Onboarding**, lalu langsung masuk ke **Beranda Proteksi** (Mode Demo).
5. Aktifkan sakelar **Proteksi Layar Anak**, lalu berikan urutan izin di bawah.
6. Atur batas jarak aman (`25–50 cm`) menggunakan tombol `-` / `+` atau *preset chips* (`30 cm`, `35 cm`, `40 cm`), dan ubah PIN default (`1234`) melalui tab **Ubah PIN**.

> 💡 **Disarankan** menggunakan perangkat fisik. Emulator jarang memiliki kamera depan yang andal untuk pengujian deteksi wajah.

## 🔑 Izin Aplikasi

Berikan izin **berurutan** saat pertama kali mengaktifkan perlindungan:

| Urutan | Izin | Fungsi |
|:------:|------|--------|
| 1️⃣ | **Notifikasi** (`POST_NOTIFICATIONS`) | Menampilkan notifikasi persisten Foreground Service (Android 13+). |
| 2️⃣ | **Tampilkan di atas aplikasi lain** (`SYSTEM_ALERT_WINDOW`) | Mengizinkan overlay hitam menutupi aplikasi lain. |
| 3️⃣ | **Kamera** (`CAMERA`) | Membaca frame kamera depan untuk deteksi wajah. |

## 🗂️ Struktur Proyek

```
LayarAnak/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/mobilpro/layaranak/
│   │   ├── MainActivity.kt          # UI, status, slider, PIN, permission
│   │   ├── EyeGuardService.kt       # Foreground service + CameraX + ML Kit
│   │   ├── WarningOverlayManager.kt # Overlay WindowManager
│   │   └── PrefsManager.kt          # SharedPreferences (PIN, threshold)
│   └── res/
│       ├── layout/activity_main.xml
│       └── layout/overlay_warning.xml
├── docs/PROGRESS.md                 # Progres & checklist pengujian
├── agent.md                         # Standar & aturan pengembangan
└── README.md
```

## 🔒 Privasi

- Semua pemrosesan wajah dilakukan **sepenuhnya di perangkat** (*on-device*).
- **Tidak ada** gambar, video, atau data biometrik yang dikirim ke server.
- Aplikasi tidak membutuhkan koneksi internet untuk fitur inti.

## 🗺️ Roadmap

| Fase | Fokus | Status |
|:----:|-------|:------:|
| **1** | **Eye Distance Guard** — deteksi jarak, overlay, PIN, slider | ✅ Selesai |
| **2** | Kalibrasi otomatis ~30 cm, peringatan suara, auto-start saat boot | 🔜 Berikutnya |
| **3** | Pelacakan lokasi GPS, Screen Time, kontrol aplikasi | 📋 Direncanakan |

## 📚 Dokumentasi

| Dokumen | Isi |
|---------|-----|
| [`agent.md`](./agent.md) | Visi, arsitektur, dan **strict constraints** untuk kontributor/AI agent. |
| [`docs/PROGRESS.md`](./docs/PROGRESS.md) | Status proyek, checklist komponen, dan log perubahan. |

---

<div align="center">

Dibuat dengan ❤️ untuk kesehatan mata anak Indonesia.

</div>
