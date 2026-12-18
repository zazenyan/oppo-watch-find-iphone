#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

# 1. Load optional local config.env (ignored by git)
BARK_BASE_URL="${BARK_BASE_URL:-}"
if [ -z "$BARK_BASE_URL" ] && [ -f "$PROJECT_DIR/config.env" ]; then
  # shellcheck disable=SC1091
  source "$PROJECT_DIR/config.env"
fi

# 2. Auto-detect Android SDK and JDK
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
if [ ! -d "$SDK_DIR" ]; then
  echo "Error: Android SDK not found. Please set ANDROID_HOME." >&2
  exit 1
fi

BUILD_TOOLS="$(ls -d "$SDK_DIR"/build-tools/* 2>/dev/null | sort -V | tail -n 1)"
PLATFORM_JAR="$(ls "$SDK_DIR"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -n 1)"
if [ -z "$BUILD_TOOLS" ] || [ -z "$PLATFORM_JAR" ]; then
  echo "Error: build-tools or android.jar not found in $SDK_DIR" >&2
  exit 1
fi

if [ -z "${JAVA_HOME:-}" ]; then
  if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  fi
fi
if [ -n "${JAVA_HOME:-}" ]; then
  export PATH="$JAVA_HOME/bin:$BUILD_TOOLS:$PATH"
else
  export PATH="$BUILD_TOOLS:$PATH"
fi

BUILD_DIR="$PROJECT_DIR/build"
GEN_DIR="$BUILD_DIR/gen"
OBJ_DIR="$BUILD_DIR/obj"
APK_DIR="$BUILD_DIR/apk"
FLAT_DIR="$BUILD_DIR/flat"
RES_DIR="$PROJECT_DIR/app/src/main/res"
KEYSTORE="$PROJECT_DIR/debug.keystore"

rm -rf "$BUILD_DIR"
mkdir -p "$GEN_DIR/com/watchmemo/findiphone" "$OBJ_DIR" "$APK_DIR" "$FLAT_DIR"

# Generate BuildConfigLocal.java (keeps personal Bark Key out of tracked source files)
cat > "$GEN_DIR/com/watchmemo/findiphone/BuildConfigLocal.java" <<EOF
package com.watchmemo.findiphone;

final class BuildConfigLocal {
    static final String BARK_BASE_URL = "${BARK_BASE_URL}";
}
EOF

if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android \
    -keypass android \
    -alias androiddebugkey \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=FindIPhone,O=OpenSource,C=CN" >/dev/null 2>&1
fi

aapt2 compile --dir "$RES_DIR" -o "$FLAT_DIR/res.zip"

aapt2 link \
  -I "$PLATFORM_JAR" \
  --manifest "$PROJECT_DIR/app/src/main/AndroidManifest.xml" \
  --java "$GEN_DIR" \
  --min-sdk-version 29 \
  --target-sdk-version 30 \
  "$FLAT_DIR/res.zip" \
  -o "$APK_DIR/base.apk"

find "$PROJECT_DIR/app/src/main/java" "$GEN_DIR" -name "*.java" > "$BUILD_DIR/sources.txt"
javac \
  --release 11 \
  -classpath "$PLATFORM_JAR" \
  -d "$OBJ_DIR" \
  @"$BUILD_DIR/sources.txt"

d8 \
  --min-api 29 \
  --lib "$PLATFORM_JAR" \
  --output "$APK_DIR" \
  $(find "$OBJ_DIR" -name "*.class")

cp "$APK_DIR/base.apk" "$APK_DIR/unaligned.apk"
(cd "$APK_DIR" && zip -qj unaligned.apk classes.dex)

zipalign -f -p 4 "$APK_DIR/unaligned.apk" "$APK_DIR/aligned.apk"
apksigner sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$APK_DIR/find-iphone-watch.apk" \
  "$APK_DIR/aligned.apk"

apksigner verify "$APK_DIR/find-iphone-watch.apk"
ls -lh "$APK_DIR/find-iphone-watch.apk"
echo "==> Build succeeded: $APK_DIR/find-iphone-watch.apk"
