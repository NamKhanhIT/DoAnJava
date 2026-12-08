#!/bin/sh
# Dùng: sh shot1.sh ten rong cao [ten rong cao ...]  -> shots/ten.png (chụp out/ten.html bằng Chrome không giao diện)
HERE=$(cd "$(dirname "$0")" && (pwd -W 2>/dev/null || pwd))
CHROME="/c/Program Files/Google/Chrome/Application/chrome.exe"
mkdir -p "$HERE/shots"
while [ $# -ge 3 ]; do
  "$CHROME" --headless=new --allow-file-access-from-files --hide-scrollbars --user-data-dir="$HERE/chrome-prof" --no-first-run \
    --screenshot="$HERE/shots/$1.png" --window-size=$2,$3 --virtual-time-budget=3000 "file:///$HERE/out/$1.html" >/dev/null 2>&1
  shift 3
done
echo done
