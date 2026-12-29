#!/usr/bin/env bash
# Builds the APK (if needed) and publishes it as a GitHub Release.
# Requires the GitHub CLI: https://cli.github.com  ->  gh auth login
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

VERSION="$(cat VERSION)"
TAG="v${VERSION}"
APK="${1:-build/app-release.apk}"

if [ ! -f "$APK" ]; then
  echo "==> APK not found, building it first"
  bash build.sh
fi

if gh release view "$TAG" > /dev/null 2>&1; then
  echo "==> release $TAG exists, replacing the asset"
  gh release upload "$TAG" "$APK" --clobber
else
  echo "==> creating release $TAG"
  gh release create "$TAG" "$APK" \
    --title "Neon Snake ${VERSION}" \
    --notes "Neon Snake ${VERSION} — a tiny neon arcade snake game for Android.

* install: \`app-release.apk\`
* minimum Android version: 8.0 (API 26)
* source: https://github.com/lndtrkn-rgb/neon-snake-android"
fi

echo "==> done: https://github.com/lndtrkn-rgb/neon-snake-android/releases/tag/${TAG}"
