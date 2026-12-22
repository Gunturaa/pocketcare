# PocketCare Linux Mint Agent

Agen Python 3 tanpa dependensi eksternal (~15 MB RAM) untuk mengontrol laptop Linux Mint dari HP Android melalui tab **Suara (Xiaozhi)** di PocketCare.

## Cara Menjalankan

```bash
bash /home/gunturaa/Documents/App-Pos/pocketcare/linux-agent/start-agent.sh
```

Saat pertama kali berjalan, agen akan membuat token unik secara otomatis di `~/.config/pocketcare-agent/config.json` lalu menampilkan:
- **Linux Agent URL**: contoh `http://192.168.1.10:8787`
- **Linux Token**: token rahasia 32 karakter

Tempelkan kedua nilai tersebut ke menu **CLOUD** di aplikasi Android PocketCare > bagian **Kontrol Laptop Linux**, lalu tekan **TES LAPTOP**.

## Aksi Allowlist yang Didukung
- `system_status` : Cek RAM, sisa disk `/home`, baterai, dan pemutar musik aktif
- `play_music` : Cari & buka musik di YouTube Music browser Linux
- `media_play_pause`, `media_next`, `media_prev` : Kontrol Spotify / Chrome / VLC lewat MPRIS2 D-Bus (atau `playerctl`)
- `set_volume`, `toggle_mute` : Atur volume sistem lewat `pactl` / `amixer`
- `open_app` : Buka aplikasi allowlist (`spotify`, `chrome`, `terminal`, `vscode`, `files`)
- `lock_screen`, `suspend` : Kunci layar Linux Mint (`cinnamon-screensaver-command`) atau mode tidur

## Akses dari Luar Wi-Fi (Dari Kos / Kampus)
Instal **Tailscale** di laptop Linux Mint dan HP Android (gratis untuk pemakaian pribadi), lalu ganti IP LAN pada URL dengan IP Tailscale laptop (`http://100.x.y.z:8787`).
