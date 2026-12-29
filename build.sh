#!/usr/bin/env bash
# Builds a signed release APK using only the Android SDK + a JDK (no Gradle needed).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
API="${COMPILE_SDK:-34}"
BT_VER="${BUILD_TOOLS_VERSION:-35.0.0}"
VERSION="$(cat "$ROOT/VERSION")"

if [ -z "$SDK" ]; then
  echo "Set ANDROID_SDK_ROOT (or ANDROID_HOME) to your Android SDK path." >&2
  exit 1
fi

BUILD_TOOLS="$SDK/build-tools/$BT_VER"
PLATFORM="$SDK/platforms/android-$API"
OUT="$ROOT/build"

for tool in "$BUILD_TOOLS/aapt2" "$BUILD_TOOLS/d8" "$BUILD_TOOLS/zipalign" "$BUILD_TOOLS/apksigner" "$PLATFORM/android.jar"; do
  [ -e "$tool" ] || { echo "Missing SDK component: $tool" >&2; exit 1; }
done

rm -rf "$OUT"
mkdir -p "$OUT/compiled" "$OUT/classes" "$OUT/dex"

echo "==> compiling resources"
"$BUILD_TOOLS/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/compiled/res.zip"

echo "==> linking resources"
# aapt2 wants the package attribute; AGP 8 does not allow it in the source manifest,
# so we inject it into a temporary copy used only for the raw SDK build.
sed 's|<manifest xmlns:android="http://schemas.android.com/apk/res/android">|<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.lndtrkn.neonsnake">|' \
  "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"

"$BUILD_TOOLS/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM/android.jar" \
  --manifest "$OUT/AndroidManifest.xml" \
  -R "$OUT/compiled/res.zip" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name "$VERSION" \
  --auto-add-overlay

echo "==> compiling java sources"
find "$ROOT/app/src/main/java" -name '*.java' > "$OUT/sources.txt"
javac -nowarn -proc:none -source 17 -target 17 -Xlint:-options \
  -classpath "$PLATFORM/android.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt"

echo "==> dexing"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BUILD_TOOLS/d8" --release --lib "$PLATFORM/android.jar" --min-api 26 \
  --output "$OUT/dex" @"$OUT/classes.txt"

echo "==> packaging"
( cd "$OUT/dex" && zip -q -j "$OUT/base.apk" classes.dex )
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "==> signing"
KS="$ROOT/keystore/neon.keystore"
KS_PASS="neonsnake"
if [ ! -f "$KS" ] && [ -f "$ROOT/keystore/neon.keystore.b64" ]; then
  base64 -d "$ROOT/keystore/neon.keystore.b64" > "$KS"
fi
if [ ! -f "$KS" ]; then
  mkdir -p "$ROOT/keystore"
  keytool -genkeypair -v -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias neon -keyalg RSA -keysize 2048 -validity 10950 \
    -dname "CN=Neon Snake, OU=Game, O=Neon Snake, L=Internet, C=US" > /dev/null
fi
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$OUT/app-release.apk" "$OUT/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --print-certs "$OUT/app-release.apk" | head -5

echo "==> done: $OUT/app-release.apk"
ls -lh "$OUT/app-release.apk"
