#!/usr/bin/env bash
# Downloads async-profiler when asprof is not already available.
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
VERSION=${ASPROF_VERSION:-4.6}
TOOLS="$ROOT/.tools"

if command -v asprof >/dev/null 2>&1; then
    echo "asprof is already on PATH"
    exit 0
fi
if [ -x "$TOOLS/asprof" ]; then
    echo "$TOOLS/asprof already installed"
    exit 0
fi

case "$(uname -s)" in
    Linux) archive="async-profiler-$VERSION-linux-$(case "$(uname -m)" in x86_64) echo x64 ;; aarch64) echo arm64 ;; *) echo unsupported ;; esac).tar.gz" ;;
    Darwin) archive="async-profiler-$VERSION-macos.zip" ;;
    *) echo "Unsupported OS; install async-profiler manually" >&2; exit 1 ;;
esac
[ "$archive" != "unsupported" ] || { echo "Unsupported architecture" >&2; exit 1; }

url="https://github.com/async-profiler/async-profiler/releases/download/v$VERSION/$archive"
mkdir -p "$TOOLS"
echo "Downloading $url"
curl -fLs "$url" -o "$TOOLS/archive"
case "$archive" in
    *.tar.gz) tar -xzf "$TOOLS/archive" -C "$TOOLS" ;;
    *.zip) unzip -q "$TOOLS/archive" -d "$TOOLS" ;;
esac
rm "$TOOLS/archive"

binary=$(find "$TOOLS" -type f -name asprof -perm -u+x | head -1)
[ -n "$binary" ] || { echo "asprof not found in the downloaded archive" >&2; exit 1; }
chmod +x "$binary"
ln -sf "$binary" "$TOOLS/asprof"
echo "Installed $TOOLS/asprof"
