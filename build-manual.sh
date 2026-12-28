#!/usr/bin/env bash
# Builds the Tile Valley APK without Gradle / Android Studio.
# Needs: JDK 17+ (javac, keytool), Android SDK build-tools 35.0.0, platform android-35, zip.
# Usage: SDK_ROOT=/path/to/android-sdk ./build-manual.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK_ROOT="${SDK_ROOT:-${ANDROID_HOME:-}}"
BT="${BT:-$SDK_ROOT/build-tools/35.0.0}"
PLATFORM_JAR="${PLATFORM_JAR:-$SDK_ROOT/platforms/android-35/android.jar}"
KS="${KS:-$ROOT/keystore/tilevalley-release.keystore}"
KS_PASS="${KS_PASS:-tilevalley}"
OUT_NAME="${OUT_NAME:-Tile Valley 1.1}"
PKG="com.tilevalley.game"
VERSION_CODE=2
VERSION_NAME="1.1"

if [ -z "$SDK_ROOT" ] && [ ! -f "$BT/aapt2" ]; then
  echo "Set SDK_ROOT (or BT and PLATFORM_JAR) to an Android SDK with build-tools 35.0.0 and platform android-35." >&2
  exit 1
fi

if [ ! -f "$KS" ]; then
  echo "Keystore not found: $KS" >&2
  echo "Create one first: keytool -genkeypair -keystore $KS -alias tilevalley -keyalg RSA -keysize 2048 -validity 10000 -storepass tilevalley -keypass tilevalley -dname \"CN=Tile Valley, O=Tile Valley, C=IR\"" >&2
  exit 1
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

# Android Studio projects take the package from build.gradle.kts (namespace),
# so the manifest has no package attribute; aapt2 needs it, so inject it in a copy.
sed 's|<manifest xmlns:android="http://schemas.android.com/apk/res/android">|<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="'"$PKG"'">|' \
  "$ROOT/app/src/main/AndroidManifest.xml" > "$WORK/AndroidManifest.xml"

"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$WORK/res.zip"
"$BT/aapt2" link -o "$WORK/unsigned.apk" -I "$PLATFORM_JAR" \
  --manifest "$WORK/AndroidManifest.xml" --java "$WORK/gen" \
  --min-sdk-version 23 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  -A "$ROOT/app/src/main/assets" "$WORK/res.zip"

mkdir -p "$WORK/classes" "$WORK/dex"
find "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
echo "$ROOT/app/src/main/java/com/tilevalley/game/MainActivity.java" >> "$WORK/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$PLATFORM_JAR" -d "$WORK/classes" @"$WORK/sources.txt"
# shellcheck disable=SC2046
"$BT/d8" --release --lib "$PLATFORM_JAR" --min-api 23 --output "$WORK/dex" $(find "$WORK/classes" -name '*.class')
( cd "$WORK/dex" && zip -q -j "$WORK/unsigned.apk" classes.dex )
"$BT/zipalign" -f -p 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias tilevalley --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$ROOT/$OUT_NAME.apk" "$WORK/aligned.apk"
"$BT/apksigner" verify --verbose "$ROOT/$OUT_NAME.apk" | head -4
echo "Built: $ROOT/$OUT_NAME.apk"
