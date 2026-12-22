#!/usr/bin/env bash
set -euo pipefail

SERVICE_DIR="$HOME/.config/systemd/user"
SERVICE_FILE="$SERVICE_DIR/pocketcare-agent.service"
mkdir -p "$SERVICE_DIR"

cat > "$SERVICE_FILE" <<EOF
[Unit]
Description=PocketCare Linux Mint Remote Control Agent
After=graphical-session.target network-online.target

[Service]
Type=simple
ExecStart=/usr/bin/python3 /home/gunturaa/Documents/App-Pos/pocketcare/linux-agent/pocketcare_linux_agent.py
Restart=on-failure
RestartSec=3
Environment=DISPLAY=:0

[Install]
WantedBy=default.target
EOF

systemctl --user daemon-reload
systemctl --user enable --now pocketcare-agent.service
systemctl --user status pocketcare-agent.service --no-pager
