#!/usr/bin/env python3
"""
PocketCare Linux Mint Agent v1.4
Lightweight HTTP JSON bridge (stdlib-only + tkinter clipboard fallback) allowing
PocketCare (Android + Xiaozhi MCP) to control media, volume, apps, screen lock,
clipboard sync, file receive, desktop screenshots, presentation slides, and boss key.
"""

from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import base64
import json
import os
import re
import secrets
import shutil
import socket
import subprocess
import time
import urllib.parse
import urllib.request
from pathlib import Path

CONFIG_DIR = Path.home() / ".config" / "pocketcare-agent"
CONFIG_FILE = CONFIG_DIR / "config.json"
DOWNLOAD_DIR = Path.home() / "Downloads" / "PocketCare"
SCREENSHOT_DIR = Path.home() / "Pictures" / "PocketCare"
DEFAULT_PORT = 8787
MAX_UPLOAD_BYTES = 20 * 1024 * 1024

ALLOWED_APPS = {
    "spotify": ["spotify"],
    "chrome": ["google-chrome"],
    "terminal": ["gnome-terminal"],
    "vscode": ["code"],
    "files": ["nemo"],
}


def load_or_create_config() -> dict:
    CONFIG_DIR.mkdir(parents=True, exist_ok=True)
    if CONFIG_FILE.exists():
        try:
            data = json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
            if data.get("token"):
                return data
        except Exception:
            pass

    cfg = {
        "token": secrets.token_hex(16),
        "port": DEFAULT_PORT,
        "host": "0.0.0.0",
    }
    CONFIG_FILE.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    os.chmod(CONFIG_FILE, 0o600)
    return cfg


def get_lan_ip() -> str:
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"


def run_cmd(cmd: list[str], timeout: int = 8) -> tuple[bool, str]:
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        out = (res.stdout or res.stderr or "").strip()
        return res.returncode == 0, out
    except Exception as exc:
        return False, str(exc)


def list_mpris_players() -> list[str]:
    ok, out = run_cmd([
        "gdbus", "call", "--session",
        "--dest", "org.freedesktop.DBus",
        "--object-path", "/org/freedesktop/DBus",
        "--method", "org.freedesktop.DBus.ListNames",
    ])
    if not ok:
        return []
    players = []
    for token in out.replace("'", " ").replace(",", " ").split():
        if token.startswith("org.mpris.MediaPlayer2."):
            players.append(token)
    return players


def control_media(command: str) -> tuple[bool, str]:
    if shutil.which("playerctl"):
        mapping = {"play_pause": "play-pause", "next": "next", "prev": "previous"}
        ok, _ = run_cmd(["playerctl", mapping[command]])
        if ok:
            return True, f"Perintah media {command} dijalankan."

    players = list_mpris_players()
    if not players:
        return False, "Tidak ada pemutar musik aktif (buka Spotify atau YouTube di Chrome dulu)."

    method_map = {
        "play_pause": "org.mpris.MediaPlayer2.Player.PlayPause",
        "next": "org.mpris.MediaPlayer2.Player.Next",
        "prev": "org.mpris.MediaPlayer2.Player.Previous",
    }
    target = players[0]
    ok, out = run_cmd([
        "gdbus", "call", "--session",
        "--dest", target,
        "--object-path", "/org/mpris/MediaPlayer2",
        "--method", method_map[command],
    ])
    short_name = target.replace("org.mpris.MediaPlayer2.", "")
    if ok:
        return True, f"Media {command} dikirim ke {short_name}."
    return False, f"Gagal mengontrol {short_name}: {out}"


def set_volume(percent: int) -> tuple[bool, str]:
    clamped = max(0, min(100, int(percent)))
    if shutil.which("pactl"):
        ok, out = run_cmd(["pactl", "set-sink-volume", "@DEFAULT_SINK@", f"{clamped}%"])
        return (True, f"Volume laptop diatur ke {clamped}%.") if ok else (False, out)
    if shutil.which("amixer"):
        ok, out = run_cmd(["amixer", "-D", "pulse", "sset", "Master", f"{clamped}%"])
        return (True, f"Volume laptop diatur ke {clamped}%.") if ok else (False, out)
    return False, "Tool pactl/amixer tidak tersedia."


def set_mute(mute: bool) -> tuple[bool, str]:
    if shutil.which("pactl"):
        val = "1" if mute else "0"
        ok, out = run_cmd(["pactl", "set-sink-mute", "@DEFAULT_SINK@", val])
        return (True, "Audio laptop dimatikan (mute).") if ok else (False, out)
    return False, "Tool pactl tidak tersedia."


def toggle_mute() -> tuple[bool, str]:
    if shutil.which("pactl"):
        ok, out = run_cmd(["pactl", "set-sink-mute", "@DEFAULT_SINK@", "toggle"])
        return (True, "Status mute laptop diubah.") if ok else (False, out)
    return False, "Tool pactl tidak tersedia."


def find_first_youtube_video_id(query: str) -> str | None:
    encoded = urllib.parse.quote_plus(query)
    search_url = f"https://www.youtube.com/results?search_query={encoded}"
    req = urllib.request.Request(
        search_url,
        headers={
            "User-Agent": "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36",
            "Accept-Language": "id,en;q=0.9",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=8) as resp:
            html = resp.read(2 * 1024 * 1024).decode("utf-8", errors="ignore")
        match = re.search(r'"videoId":"([a-zA-Z0-9_-]{11})"', html)
        return match.group(1) if match else None
    except Exception:
        return None


def play_music_on_linux(query: str, source: str = "") -> tuple[bool, str]:
    raw = query.strip()
    lower = raw.lower()
    use_spotify = source.lower() == "spotify" or "spotify" in lower

    cleaned = re.sub(r"\b(di\s+)?(youtube|spotify|yt|musik|music)\b", " ", raw, flags=re.IGNORECASE)
    cleaned = re.sub(r"\s+", " ", cleaned).strip()

    if not cleaned:
        if use_spotify and shutil.which("spotify"):
            players = [p for p in list_mpris_players() if "spotify" in p.lower()]
            if players:
                return control_media("play_pause")
            subprocess.Popen(["spotify"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            return True, "Membuka aplikasi Spotify di laptop."
        return control_media("play_pause")

    if use_spotify:
        encoded = urllib.parse.quote(cleaned)
        target_uri = f"spotify:search:{encoded}" if shutil.which("spotify") else f"https://open.spotify.com/search/{encoded}"
        try:
            subprocess.Popen(["xdg-open", target_uri], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            return True, f"Membuka '{cleaned}' di Spotify laptop."
        except Exception as exc:
            return False, f"Gagal membuka Spotify: {exc}"

    video_id = find_first_youtube_video_id(cleaned)
    if video_id:
        watch_url = f"https://www.youtube.com/watch?v={video_id}"
        try:
            browser = shutil.which("google-chrome") or shutil.which("xdg-open")
            if browser and browser.endswith("google-chrome"):
                subprocess.Popen([browser, watch_url], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            else:
                subprocess.Popen(["xdg-open", watch_url], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            return True, f"Langsung memutar '{cleaned}' di YouTube laptop."
        except Exception as exc:
            return False, f"Gagal membuka YouTube: {exc}"

    encoded = urllib.parse.quote_plus(cleaned)
    fallback_url = f"https://www.youtube.com/results?search_query={encoded}"
    try:
        subprocess.Popen(["xdg-open", fallback_url], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, f"Membuka pencarian YouTube '{cleaned}' di laptop."
    except Exception as exc:
        return False, f"Gagal membuka YouTube: {exc}"


def open_allowed_app(app_key: str) -> tuple[bool, str]:
    key = app_key.strip().lower()
    cmd = ALLOWED_APPS.get(key)
    if not cmd:
        return False, f"Aplikasi '{key}' tidak ada di allowlist ({', '.join(ALLOWED_APPS.keys())})."
    if not shutil.which(cmd[0]):
        return False, f"Binary '{cmd[0]}' belum terpasang di laptop."
    try:
        subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, f"Aplikasi {key} dibuka di laptop."
    except Exception as exc:
        return False, str(exc)


def lock_screen() -> tuple[bool, str]:
    if shutil.which("cinnamon-screensaver-command"):
        ok, _ = run_cmd(["cinnamon-screensaver-command", "-l"])
        if ok:
            return True, "Layar Linux Mint dikunci."
    ok, out = run_cmd(["loginctl", "lock-session"])
    return (True, "Layar laptop dikunci.") if ok else (False, out)


def boss_key() -> tuple[bool, str]:
    set_mute(True)
    ok, msg = lock_screen()
    return ok, "Boss Key aktif: audio dimute dan layar laptop dikunci." if ok else msg


def suspend_laptop() -> tuple[bool, str]:
    try:
        subprocess.Popen(["systemctl", "suspend"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, "Laptop masuk mode tidur (suspend)."
    except Exception as exc:
        return False, str(exc)


def set_brightness(percent: int) -> tuple[bool, str]:
    pct = max(10, min(100, int(percent)))
    if shutil.which("brightnessctl"):
        ok, out = run_cmd(["brightnessctl", "set", f"{pct}%"])
        if ok:
            return True, f"Kecerahan layar laptop diatur ke {pct}%."
    if shutil.which("xrandr"):
        ok_list, out_list = run_cmd(["xrandr", "--query"])
        if ok_list:
            for line in out_list.splitlines():
                if " connected" in line:
                    display = line.split()[0]
                    val = round(pct / 100.0, 2)
                    ok_set, _ = run_cmd(["xrandr", "--output", display, "--brightness", str(val)])
                    if ok_set:
                        return True, f"Kecerahan layar ({display}) diatur ke {pct}%."
    return False, "Tidak menemukan brightnessctl/xrandr untuk mengatur kecerahan layar."


def schedule_shutdown(minutes: int) -> tuple[bool, str]:
    mins = max(1, min(720, int(minutes)))
    ok, out = run_cmd(["shutdown", "-h", f"+{mins}"])
    if ok:
        return True, f"Laptop dijadwalkan mati otomatis dalam {mins} menit."
    return False, f"Gagal menjadwalkan shutdown: {out}"


def cancel_shutdown() -> tuple[bool, str]:
    ok, out = run_cmd(["shutdown", "-c"])
    if ok:
        return True, "Jadwal mati otomatis laptop dibatalkan."
    return False, f"Tidak ada jadwal shutdown aktif atau gagal membatalkan: {out}"


def clipboard_get() -> tuple[bool, str, str]:
    if shutil.which("xclip"):
        ok, out = run_cmd(["xclip", "-o", "-selection", "clipboard"])
        if ok:
            return True, "Clipboard laptop berhasil dibaca.", out
    if shutil.which("xsel"):
        ok, out = run_cmd(["xsel", "--clipboard", "--output"])
        if ok:
            return True, "Clipboard laptop berhasil dibaca.", out
    # Native Python tkinter fallback (available on Linux Mint without extra packages)
    try:
        code = "import tkinter as tk; r=tk.Tk(); r.withdraw(); print(r.clipboard_get()); r.destroy()"
        ok, out = run_cmd(["python3", "-c", code], timeout=5)
        if ok:
            return True, "Clipboard laptop berhasil dibaca.", out
        return False, "Clipboard laptop kosong.", ""
    except Exception as exc:
        return False, f"Gagal membaca clipboard: {exc}", ""


def clipboard_set(text: str) -> tuple[bool, str]:
    if not text:
        return False, "Teks clipboard kosong."
    if shutil.which("xclip"):
        try:
            subprocess.run(["xclip", "-selection", "clipboard"], input=text.encode("utf-8"), check=True, timeout=5)
            return True, f"Teks ({len(text)} karakter) disalin ke clipboard laptop."
        except Exception:
            pass
    if shutil.which("xsel"):
        try:
            subprocess.run(["xsel", "--clipboard", "--input"], input=text.encode("utf-8"), check=True, timeout=5)
            return True, f"Teks ({len(text)} karakter) disalin ke clipboard laptop."
        except Exception:
            pass
    # Keep a short-lived tkinter owner or advise xclip for persistent X11 selection.
    try:
        encoded = base64.b64encode(text.encode("utf-8")).decode("ascii")
        script = (
            "import base64, tkinter as tk, time; "
            "r=tk.Tk(); r.withdraw(); r.clipboard_clear(); "
            f"r.clipboard_append(base64.b64decode('{encoded}').decode('utf-8')); r.update(); time.sleep(15); r.destroy()"
        )
        subprocess.Popen(["python3", "-c", script], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, f"Teks ({len(text)} karakter) dikirim ke clipboard laptop (siap Ctrl+V)."
    except Exception as exc:
        return False, f"Gagal menulis clipboard: {exc}"


def take_screenshot() -> tuple[bool, str, str]:
    SCREENSHOT_DIR.mkdir(parents=True, exist_ok=True)
    ts = time.strftime("%Y%m%d_%H%M%S")
    out_file = SCREENSHOT_DIR / f"screenshot_{ts}.png"

    if shutil.which("gnome-screenshot"):
        ok, out = run_cmd(["gnome-screenshot", "-f", str(out_file)], timeout=10)
    elif shutil.which("scrot"):
        ok, out = run_cmd(["scrot", str(out_file)], timeout=10)
    else:
        return False, "Tool gnome-screenshot/scrot tidak ditemukan.", ""

    if not ok or not out_file.exists():
        return False, f"Gagal mengambil screenshot: {out}", ""
    size_kb = out_file.stat().st_size // 1024
    return True, f"Screenshot tersimpan di ~/Pictures/PocketCare/{out_file.name} ({size_kb} KB).", str(out_file)


def send_slide_key(direction: str) -> tuple[bool, str]:
    key = "Right" if direction == "next" else "Left"
    if shutil.which("xdotool"):
        ok, out = run_cmd(["xdotool", "key", key])
        return (True, f"Slide {direction} dikirim.") if ok else (False, out)
    return False, "Pasang xdotool dulu (sudo apt install xdotool) untuk remote slide presentasi."


def receive_file(file_name: str, b64_data: str) -> tuple[bool, str, str]:
    if not b64_data:
        return False, "Data file kosong.", ""
    safe_name = "".join(c if c.isalnum() or c in "._-" else "_" for c in (file_name or f"file_{int(time.time())}"))[:100]
    try:
        raw = base64.b64decode(b64_data)
    except Exception as exc:
        return False, f"Base64 tidak valid: {exc}", ""
    if len(raw) > MAX_UPLOAD_BYTES:
        return False, "Ukuran file melebihi batas 20 MB.", ""

    DOWNLOAD_DIR.mkdir(parents=True, exist_ok=True)
    target = DOWNLOAD_DIR / safe_name
    target.write_bytes(raw)
    size_kb = max(1, len(raw) // 1024)
    return True, f"File '{safe_name}' ({size_kb} KB) diterima di ~/Downloads/PocketCare/.", str(target)


def read_system_status() -> dict:
    mem_total_mb = 0
    mem_avail_mb = 0
    try:
        with open("/proc/meminfo", "r", encoding="utf-8") as f:
            for line in f:
                if line.startswith("MemTotal:"):
                    mem_total_mb = int(line.split()[1]) // 1024
                elif line.startswith("MemAvailable:"):
                    mem_avail_mb = int(line.split()[1]) // 1024
    except Exception:
        pass

    disk_home = shutil.disk_usage(str(Path.home()))
    disk_root = shutil.disk_usage("/")

    battery_pct = None
    for bat in sorted(Path("/sys/class/power_supply").glob("BAT*/capacity")):
        try:
            battery_pct = int(bat.read_text(encoding="utf-8").strip())
            break
        except Exception:
            pass

    load1 = os.getloadavg()[0] if hasattr(os, "getloadavg") else 0.0
    return {
        "hostname": socket.gethostname(),
        "ramFreeMb": mem_avail_mb,
        "ramTotalMb": mem_total_mb,
        "homeFreeGb": round(disk_home.free / (1024 ** 3), 1),
        "rootFreeGb": round(disk_root.free / (1024 ** 3), 1),
        "batteryPercent": battery_pct,
        "load1m": round(load1, 2),
        "activePlayers": [p.replace("org.mpris.MediaPlayer2.", "") for p in list_mpris_players()],
    }


def make_handler(expected_token: str):
    class AgentHandler(BaseHTTPRequestHandler):
        def log_message(self, fmt, *args):
            ts = time.strftime("%H:%M:%S")
            print(f"[{ts}] {self.address_string()} - {fmt % args}", flush=True)

        def send_json(self, code: int, obj: dict):
            raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)

        def is_authed(self, body_token: str = "") -> bool:
            header_token = self.headers.get("X-PocketCare-Token", "").strip()
            candidate = header_token or body_token.strip()
            return bool(candidate) and secrets.compare_digest(candidate, expected_token)

        def do_GET(self):
            parsed = urllib.parse.urlparse(self.path)
            qs = urllib.parse.parse_qs(parsed.query)
            token = (qs.get("token") or [""])[0]

            if parsed.path == "/health":
                self.send_json(200, {"ok": True, "service": "PocketCare Linux Agent", "version": "1.4.0"})
                return

            if not self.is_authed(token):
                self.send_json(401, {"ok": False, "message": "Token tidak valid."})
                return

            if parsed.path == "/ping":
                st = read_system_status()
                self.send_json(200, {
                    "ok": True,
                    "message": f"Tersambung ke laptop {st['hostname']} v1.4 (RAM bebas {st['ramFreeMb']} MB)",
                    "status": st,
                })
                return

            self.send_json(404, {"ok": False, "message": "Endpoint tidak ditemukan."})

        def do_POST(self):
            try:
                length = int(self.headers.get("Content-Length", "0"))
                if length <= 0 or length > 28 * 1024 * 1024:
                    self.send_json(400, {"ok": False, "message": "Ukuran payload tidak valid."})
                    return
                payload = json.loads(self.rfile.read(length).decode("utf-8"))
            except Exception as exc:
                self.send_json(400, {"ok": False, "message": f"JSON tidak valid: {exc}"})
                return

            if not self.is_authed(str(payload.get("token", ""))):
                self.send_json(401, {"ok": False, "message": "Token Linux Agent tidak valid."})
                return

            action = str(payload.get("action", "")).strip()
            if action == "ping":
                st = read_system_status()
                self.send_json(200, {
                    "ok": True,
                    "message": f"Tersambung ke {st['hostname']} v1.4 (RAM bebas {st['ramFreeMb']} MB)",
                    "status": st,
                })
            elif action == "system_status":
                st = read_system_status()
                bat_text = f", baterai {st['batteryPercent']}%" if st["batteryPercent"] is not None else ""
                msg = (
                    f"Laptop {st['hostname']}: RAM bebas {st['ramFreeMb']} dari {st['ramTotalMb']} MB, "
                    f"sisa disk home {st['homeFreeGb']} GB{bat_text}."
                )
                self.send_json(200, {"ok": True, "message": msg, "status": st})
            elif action in ("media_play_pause", "media_next", "media_prev"):
                cmd = action.replace("media_", "")
                ok, msg = control_media(cmd)
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "play_music":
                ok, msg = play_music_on_linux(
                    str(payload.get("query", "")),
                    str(payload.get("source", ""))
                )
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "set_volume":
                ok, msg = set_volume(int(payload.get("value", 50)))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "toggle_mute":
                ok, msg = toggle_mute()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "open_app":
                ok, msg = open_allowed_app(str(payload.get("app", "")))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "lock_screen":
                ok, msg = lock_screen()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "boss_key":
                ok, msg = boss_key()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "suspend":
                ok, msg = suspend_laptop()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "set_brightness":
                ok, msg = set_brightness(int(payload.get("value", 70)))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "shutdown_timer":
                ok, msg = schedule_shutdown(int(payload.get("minutes", 30)))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "cancel_shutdown":
                ok, msg = cancel_shutdown()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "clipboard_get":
                ok, msg, clip = clipboard_get()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg, "clipboard": clip})
            elif action == "clipboard_set":
                ok, msg = clipboard_set(str(payload.get("text", "")))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "screenshot":
                ok, msg, path = take_screenshot()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg, "path": path})
            elif action in ("slide_next", "slide_prev"):
                ok, msg = send_slide_key("next" if action == "slide_next" else "prev")
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            elif action == "upload_file":
                ok, msg, path = receive_file(str(payload.get("fileName", "")), str(payload.get("base64Data", "")))
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg, "path": path})
            else:
                self.send_json(400, {"ok": False, "message": f"Aksi '{action}' tidak dikenal."})

    return AgentHandler


def main():
    cfg = load_or_create_config()
    host = cfg.get("host", "0.0.0.0")
    port = int(cfg.get("port", DEFAULT_PORT))
    token = cfg["token"]
    lan_ip = get_lan_ip()

    print("=== PocketCare Linux Mint Agent v1.4 Aktif ===", flush=True)
    print(f"Linux Agent URL : http://{lan_ip}:{port}", flush=True)
    print(f"Waydroid URL    : http://192.168.240.1:{port}", flush=True)
    print(f"Linux Token     : {token}", flush=True)

    server = ThreadingHTTPServer((host, port), make_handler(token))
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nAgent dihentikan.")


if __name__ == "__main__":
    main()
