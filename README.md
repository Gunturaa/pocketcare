# PocketCare

Aplikasi otomatisasi pribadi dan perawatan perangkat Android (RAM 3 GB / Storage 32 GB) yang menggabungkan **Kotlin Native (Jetpack Compose)** di perangkat dengan **Google Apps Script (Google Sheets, Google Drive, Telegram Bot)** sebagai backend serverless gratis.

## Arsitektur Sistem

```
[Android APK - Kotlin Native + SQLite Offline-First]
   |-- StorageScanner (File Besar, APK Bekas, WA Media, Screenshot, SHA-256 Duplikat)
   |-- DeviceMonitor + UsageStats + Accessibility Auto-Hibernate (RAM 3 GB Guard)
   |-- NotificationListener (Parser QRIS/e-Wallet/m-Banking + Penjaga Phishing .apk)
   |-- WorkManager (Sinkronisasi terjadwal hemat baterai & opsi khusus Wi-Fi)
          |
          | HTTPS POST JSON (token auth + manual 302 redirect handling)
          v
[Google Apps Script Web App - gas-backend/Code.gs]
   |-- Google Sheets (Finance, OffloadLog, SecurityAlerts, DeviceLogs)
   |-- Google Drive  (PocketCare_Cloud_Offload / YYYY-MM_<Category>)
   |-- Telegram Bot  (Alert keamanan instan + ringkasan harian pukul 21:00 WIB)
```

## Modul Utama

1. **Pembersih Memori & Cloud Offload (32 GB)**
   - Memindai file > 20 MB, file `.apk` bekas instalasi, screenshot berusia > 7 hari, media WhatsApp, dan file duplikat (metode 2 tahap: kelompok ukuran + SHA-256 agar hemat RAM).
   - **Cloud Offload**: Mengunggah file pilihan ke folder bulanan Google Drive lewat Apps Script, lalu menghapus salinan lokal hanya setelah Drive mengembalikan konfirmasi `fileId`.
2. **RAM Guard & Auto-Hibernate (3 GB)**
   - Membaca kapasitas RAM aktual lewat `ActivityManager.MemoryInfo` dan daftar aplikasi aktif 24 jam terakhir lewat `UsageStatsManager`.
   - Mendukung pembukaan cepat Info Aplikasi serta layanan opsional `AccessibilityService` (`PocketHibernateAccessibilityService`) untuk membantu menekan *Paksa Berhenti* saat sesi hibernasi dimulai secara eksplisit.
3. **Auto-Finance & Penjaga Phishing**
   - `PocketNotificationListener` menangkap notifikasi transaksi dari GoPay, DANA, OVO, BCA, BRI, Mandiri, ShopeePay, SeaBank, dan Bank Jago, menyimpannya offline ke SQLite, lalu menyinkronkannya ke Google Sheets.
   - Memeriksa notifikasi chat (WhatsApp, Telegram, SMS) untuk mendeteksi lampiran `.apk` atau tautan phishing modus undangan/resi, lalu memunculkan peringatan lokal serta mengirim alert ke Telegram.
4. **Tema Obsidian & Warm Sand (Light/Dark Toggle)**
   - Antarmuka menggunakan kontras tinggi (WCAG AA) dengan toggle langsung antara mode gelap *Obsidian* dan mode terang *Alabaster* (detail di [`DESIGN.md`](./DESIGN.md)).

## Struktur Folder

- `android-app/` : Source code Android Kotlin Native + Jetpack Compose + Unit Tests
- `gas-backend/` : Script backend Google Apps Script (`Code.gs`, `appsscript.json`, [`SETUP.md`](./gas-backend/SETUP.md))
- `.github/workflows/build-apk.yml` : Workflow GitHub Actions untuk menjalankan unit test dan menghasilkan file `.apk` secara otomatis tanpa perlu memasang Android Studio di laptop

## Cara Build APK

### Opsi 1: Otomatis via GitHub Actions (Tanpa Install Android Studio)
1. Push folder `pocketcare` ke repository GitHub baru.
2. Buka tab **Actions** > **Build PocketCare APK** > klik **Run workflow** (atau otomatis jalan tiap `git push`).
3. Setelah selesai, unduh file `.apk` dari bagian **Artifacts** (`PocketCare-debug-apk` atau `PocketCare-release-apk`) dan instal di HP Android kamu.

### Opsi 2: Lokal di Android Studio / Gradle
1. Pastikan JDK 17 dan Android SDK 35 terpasang.
2. Buka folder `pocketcare/android-app` di Android Studio, atau jalankan:
   ```bash
   cd android-app
   gradle testDebugUnitTest assembleDebug
   ```

## Setup Cloud Backend (Google Apps Script)
Ikuti panduan 5 menit di [`gas-backend/SETUP.md`](./gas-backend/SETUP.md).
