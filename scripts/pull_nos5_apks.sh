#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="${1:-./nos5_apks}"
mkdir -p "$OUT_DIR"

PACKAGES=(
  "com.nothing.launcher"
  "com.android.systemui"
  "com.android.settings"
)

echo "Checking ADB connection..."
adb wait-for-device

for pkg in "${PACKAGES[@]}"; do
  echo "Pulling $pkg ..."
  apk_path="$(adb shell pm path "$pkg" | head -n 1 | sed 's/package://g' | tr -d '\r')"
  if [[ -z "$apk_path" ]]; then
    echo "  [skip] $pkg not found"
    continue
  fi
  adb pull "$apk_path" "$OUT_DIR/${pkg}.apk"
done

echo "Done! Open these APKs in jadx-gui to verify exact Nothing OS 5.0 class/method mappings for Phase 2–4."
