#!/usr/bin/env bash
set -euo pipefail

echo "=== Waydroid Gaming + PocketCare Installer (Intel Iris Xe / Linux Mint noble) ==="

echo "[1/5] Memasang dependensi sistem & Weston..."
sudo apt update
sudo apt install -y curl ca-certificates weston git lzip sqlite3 python3-venv python3-pip

echo "[2/5] Menambahkan repository resmi Waydroid (codename: noble)..."
curl -s https://repo.waydro.id | sudo bash -s noble

echo "[3/5] Memasang Waydroid & memuat modul kernel binder_linux..."
sudo apt install -y waydroid
sudo modprobe binder_linux || true

echo "[4/5] Mengunduh image Android GAPPS (Play Store, ~1.3 GB)..."
sudo waydroid init -s GAPPS -f
sudo systemctl enable --now waydroid-container

echo "[5/5] Memasang libhoudini (ARM translation khusus CPU Intel untuk Mobile Legends)..."
WORKDIR="/tmp/waydroid_script"
rm -rf "$WORKDIR"
git clone --depth=1 https://github.com/casualsnek/waydroid_script.git "$WORKDIR"
python3 -m venv "$WORKDIR/venv"
"$WORKDIR/venv/bin/pip" install -q -r "$WORKDIR/requirements.txt"
sudo "$WORKDIR/venv/bin/python" "$WORKDIR/main.py" install libhoudini

echo ""
echo "=== Instalasi Waydroid + GAPPS + libhoudini Selesai! ==="
echo ""
echo "PENTING (1 kali saja agar Play Store bisa login):"
echo "1. Jalankan Waydroid dulu:"
echo "   bash /home/gunturaa/Documents/App-Pos/pocketcare/scripts/run-pocketcare-waydroid.sh game"
echo "2. Jika Play Store menampilkan 'Device is not certified', buka terminal baru saat Waydroid aktif lalu jalankan:"
echo "   sudo waydroid shell -- sh -c 'ANDROID_RUNTIME_ROOT=/apex/com.android.runtime ANDROID_DATA=/data ANDROID_TZDATA_ROOT=/apex/com.android.tzdata ANDROID_I18N_ROOT=/apex/com.android.i18n sqlite3 /data/data/com.google.android.gsf/databases/gservices.db \"select value from main where name = \\\"android_id\\\";\"'"
echo "3. Daftarkan angka Android ID tersebut di: https://www.google.com/android/uncertified"
echo "4. Restart Waydroid, login Play Store, lalu instal Mobile Legends!"
