# Setup Google Apps Script Backend (PocketCare Cloud)

Backend ini 100% gratis tanpa VPS, menggunakan Google Sheets (database), Google Drive (cloud offload untuk menghemat storage 32GB), dan Telegram Bot (opsional untuk ringkasan harian & alert phishing).

## Langkah Deploy (5 Menit)

1. Buka [script.google.com](https://script.google.com) dan buat project baru bernama **PocketCare Cloud**.
2. Hapus isi `Code.gs` bawaan, lalu tempel seluruh isi file [`Code.gs`](./Code.gs).
3. Di menu kiri **Project Settings**, centang **Show "appsscript.json" manifest file in editor**, lalu ganti isinya dengan [`appsscript.json`](./appsscript.json).
4. Kembali ke `Code.gs`, pilih fungsi `setupProject` pada dropdown atas, lalu klik **Run**.
5. Izinkan akses Google Sheets & Google Drive saat diminta.
6. Buka tab **Execution Log** di bagian bawah:
   - Catat nilai `apiToken`
   - Catat link `spreadsheetUrl` dan `driveFolderUrl`
7. Klik **Deploy > New deployment**:
   - Type: **Web app**
   - Execute as: **Me**
   - Who has access: **Anyone** (endpoint tetap aman karena wajib mengirim `apiToken` unik di setiap request)
   - Klik **Deploy**, lalu salin **Web app URL** (`https://script.google.com/macros/s/.../exec`).
8. Masukkan **Web app URL** dan **API Token** tersebut ke menu **Pengaturan Cloud** di aplikasi Android PocketCare, lalu tekan **Tes Koneksi**.

## Opsional: Aktifkan Notifikasi Telegram
1. Buat bot di `@BotFather` dan dapatkan `TELEGRAM_BOT_TOKEN`.
2. Dapatkan `TELEGRAM_CHAT_ID` lewat `@userinfobot`.
3. Di Apps Script, buka **Project Settings > Script Properties**, lalu tambahkan dua properti:
   - `TELEGRAM_BOT_TOKEN`
   - `TELEGRAM_CHAT_ID`
4. Mulai pukul 21:00 WIB setiap hari, `runDailySummary` otomatis mengirim ringkasan pengeluaran, total MB file yang di-offload ke Drive, dan log peringatan keamanan ke Telegram.
