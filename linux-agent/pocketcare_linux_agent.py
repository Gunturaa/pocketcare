#!/usr/bin/env python3
"""
PocketCare Linux Mint Agent
Lightweight HTTP JSON bridge (stdlib-only) allowing PocketCare Voice (Android)
to control media, volume, apps, screen lock, and query live laptop telemetry.
Uses a strict action allowlist and bearer/header token authentication.
"""

from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
import secrets
import shutil
import socket
import subprocess
import time
import urllib.parse
from pathlib import Path

CONFIG_DIR = Path.home() / ".config" / "pocketcare-agent"
CONFIG_FILE = CONFIG_DIR / "config.json"
DEFAULT_PORT = 8787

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


def run_cmd(cmd: list[str], timeout: int = 5) -> tuple[bool, str]:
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
        ok, out = run_cmd(["playerctl", mapping[command]])
        if ok:
            return True, f"Perintah media {command} dijalankan via playerctl."

    # Fallback to native MPRIS2 over gdbus (built into Linux Mint)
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
        return True, f"Media {command} berhasil dikirim ke {short_name}."
    return False, f"Gagal mengontrol {short_name}: {out}"


def set_volume(percent: int) -> tuple[bool, str]:
    clamped = max(0, min(100, int(percent)))
    if shutil.which("pactl"):
        ok, out = run_cmd(["pactl", "set-sink-volume", "@DEFAULT_SINK@", f"{clamped}%"])
        if ok:
            return True, f"Volume laptop diatur ke {clamped}%."
        return False, out
    if shutil.which("amixer"):
        ok, out = run_cmd(["amixer", "-D", "pulse", "sset", "Master", f"{clamped}%"])
        if ok:
            return True, f"Volume laptop diatur ke {clamped}%."
        return False, out
    return False, "Tool pactl/amixer tidak tersedia."


def toggle_mute() -> tuple[bool, str]:
    if shutil.which("pactl"):
        ok, out = run_cmd(["pactl", "set-sink-mute", "@DEFAULT_SINK@", "toggle"])
        return (True, "Status mute laptop diubah.") if ok else (False, out)
    return False, "Tool pactl tidak tersedia."


def play_music_on_linux(query: str) -> tuple[bool, str]:
    cleaned = query.strip()
    if not cleaned:
        return control_media("play_pause")

    encoded = urllib.parse.quote_plus(cleaned)
    url = f"https://music.youtube.com/search?q={encoded}"
    try:
        subprocess.Popen(["xdg-open", url], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, f"Membuka pencarian musik '{cleaned}' di laptop Linux."
    except Exception as exc:
        return False, f"Gagal membuka browser musik: {exc}"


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
        ok, out = run_cmd(["cinnamon-screensaver-command", "-l"])
        if ok:
            return True, "Layar Linux Mint dikunci."
    ok, out = run_cmd(["loginctl", "lock-session"])
    return (True, "Layar laptop dikunci.") if ok else (False, out)


def suspend_laptop() -> tuple[bool, str]:
    try:
        subprocess.Popen(["systemctl", "suspend"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return True, "Laptop masuk mode tidur (suspend)."
    except Exception as exc:
        return False, str(exc)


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
                self.send_json(200, {"ok": True, "service": "PocketCare Linux Agent"})
                return

            if not self.is_authed(token):
                self.send_json(401, {"ok": False, "message": "Token tidak valid."})
                return

            if parsed.path == "/ping":
                st = read_system_status()
                self.send_json(200, {
                    "ok": True,
                    "message": f"Tersambung ke laptop {st['hostname']} (RAM bebas {st['ramFreeMb']} MB)",
                    "status": st,
                })
                return

            self.send_json(404, {"ok": False, "message": "Endpoint tidak ditemukan."})

        def do_POST(self):
            try:
                length = int(self.headers.get("Content-Length", "0"))
                if length <= 0 or length > 65536:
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
                    "message": f"Tersambung ke {st['hostname']} (RAM bebas {st['ramFreeMb']} MB)",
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
                ok, msg = play_music_on_linux(str(payload.get("query", "")))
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
            elif action == "suspend":
                ok, msg = suspend_laptop()
                self.send_json(200 if ok else 422, {"ok": ok, "message": msg})
            else:
                self.send_json(400, {"ok": False, "message": f"Aksi '{action}' tidak dikenal."})

    return AgentHandler


def main():
    cfg = load_or_create_config()
    host = cfg.get("host", "0.0.0.0")
    port = int(cfg.get("port", DEFAULT_PORT))
    token = cfg["token"]
    lan_ip = get_lan_ip()

    print("=== PocketCare Linux Mint Agent Aktif ===", flush=True)
    print(f"Linux Agent URL : http://{lan_ip}:{port}", flush=True)
    print(f"Linux Token     : {token}", flush=True)
    print(f"File Konfigurasi: {CONFIG_FILE}", flush=True)
    print("Masukkan URL & Token di atas ke menu CLOUD > Kontrol Laptop Linux di APK PocketCare.", flush=True)

    server = ThreadingHTTPServer((host, port), make_handler(token))
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nAgent dihentikan.")


if __name__ == "__main__":
    main()
