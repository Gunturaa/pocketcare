#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-phone}"
APK_PATH="/home/gunturaa/Documents/App-Pos/pocketcare/releases/PocketCare-v1.3.0-xiaozhi-native.apk"

if [ "$MODE" = "game" ]; then
    WIN_W=1280
    WIN_H=720
    echo "Mode Gaming Landscape (${WIN_W}x${WIN_H}) untuk Mobile Legends..."
else
    WIN_W=460
    WIN_H=900
    echo "Mode HP Portrait (${WIN_W}x${WIN_H}) untuk PocketCare..."
fi

sudo systemctl start waydroid-container

weston --width="$WIN_W" --height="$WIN_H" --shell=desktop-shell.so &
WESTON_PID=$!

sleep 2
WAYLAND_SOCK=$(ls -1 "${XDG_RUNTIME_DIR}"/wayland-* 2>/dev/null | grep -v '\.lock$' | tail -n 1 || true)
if [ -z "$WAYLAND_SOCK" ]; then
    echo "Socket Wayland tidak ditemukan. Buka terminal di jendela Weston lalu ketik: waydroid show-full-ui"
    wait "$WESTON_PID"
    exit 0
fi

export WAYLAND_DISPLAY="$(basename "$WAYLAND_SOCK")"
waydroid session start &
sleep 8

if [ "$MODE" = "phone" ] && [ -f "$APK_PATH" ]; then
    echo "Memasang PocketCare v1.1.0 Neo-Brutalism..."
    waydroid app install "$APK_PATH" || true
fi

waydroid show-full-ui &
echo "Waydroid aktif (${WIN_W}x${WIN_H}). Tutup jendela Weston saat selesai agar RAM langsung bebas."
wait "$WESTON_PID"
waydroid session stop || true
