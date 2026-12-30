#!/usr/bin/env bash
# MoodLog: быстрая сборка APK (Linux / macOS).
#   ./build.sh          — debug APK в dist/
#   ./build.sh release  — release APK в dist/
#   ./build.sh test     — сначала юнит-тесты, потом debug APK
# Нужны JDK 17+ и Android SDK (platform 35+). Скрипт сам ищет JDK и SDK и при необходимости создаёт local.properties.
set -e
cd "$(dirname "$0")"
MODE="${1:-debug}"

# --- JDK 17+ ---
if [ -z "${JAVA_HOME:-}" ]; then
  for j in "$HOME/android-studio/jbr" "/opt/android-studio/jbr" \
           "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
           "$HOME/.jdks/"*; do
    if [ -x "$j/bin/java" ]; then export JAVA_HOME="$j"; break; fi
  done
fi
if [ -x "${JAVA_HOME:-}/bin/java" ]; then
  echo "JDK: $JAVA_HOME"
else
  echo "JDK 17+ не найден — установите JDK 17 или задайте JAVA_HOME"; exit 1
fi

# --- Android SDK ---
SDK=""
if [ -f local.properties ]; then
  SDK=$(sed -n 's/^sdk\.dir=//p' local.properties | tr -d '\\r' | sed 's/\\\\//g')
else
  for d in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" /opt/android-sdk; do
    if [ -n "$d" ] && [ -d "$d/platforms" ]; then SDK="$d"; break; fi
  done
  if [ -n "$SDK" ]; then echo "sdk.dir=$SDK" > local.properties; fi
fi
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then
  echo "Android SDK не найден — установите Android Studio или задайте ANDROID_HOME / local.properties"; exit 1
fi
echo "SDK: $SDK"

# --- Gradle ---
GRADLE="./gradlew"
if [ ! -f "$GRADLE" ]; then GRADLE="gradle"; fi
if [ "$GRADLE" = "./gradlew" ]; then chmod +x "$GRADLE"; fi
if [ "$GRADLE" = "gradle" ] && ! command -v gradle >/dev/null 2>&1; then
  echo "Нет ./gradlew и нет gradle в PATH"; exit 1
fi

# --- сборка ---
if [ "$MODE" = "test" ]; then
  echo "== юнит-тесты =="
  "$GRADLE" :app:testDebugUnitTest --console=plain || echo "[WARN] тесты упали — собираю APK всё равно"
fi
if [ "$MODE" = "release" ]; then TASK=":app:assembleRelease"; SUB="release"; else TASK=":app:assembleDebug"; SUB="debug"; fi
"$GRADLE" "$TASK" --console=plain

mkdir -p dist
cp app/build/outputs/apk/"$SUB"/*.apk dist/
echo
echo "Готово: $(ls -t dist/*.apk | head -1)"
