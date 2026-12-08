#!/usr/bin/env bash
set -euo pipefail

# Build CapriCore Android directly on-device in Termux (aarch64).
# Prerequisites in Termux:
#   pkg update && pkg install -y openjdk-17 gradle aapt2 android-tools

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

AAPT2_BIN="${ANDROID_AAPT2_BIN:-$(command -v aapt2 || true)}"
if [[ -z "$AAPT2_BIN" && -n "${PREFIX:-}" && -x "${PREFIX}/bin/aapt2" ]]; then
  AAPT2_BIN="${PREFIX}/bin/aapt2"
fi

if [[ -z "$AAPT2_BIN" ]]; then
  echo "Error: Termux aapt2 binary not found. Install it with: pkg install aapt2" >&2
  exit 1
fi

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  for candidate in "${HOME}/android-sdk" "${PREFIX:-/data/data/com.termux/files/usr}/opt/android-sdk"; do
    if [[ -d "$candidate" ]]; then
      export ANDROID_HOME="$candidate"
      export ANDROID_SDK_ROOT="$candidate"
      break
    fi
  done
fi

if [[ -z "${ANDROID_HOME:-}" ]]; then
  echo "Warning: ANDROID_HOME is not set. Ensure sdk.dir is configured in local.properties or export ANDROID_HOME." >&2
fi

if command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD=(gradle)
elif [[ -x "./gradlew" ]]; then
  GRADLE_CMD=(./gradlew)
else
  echo "Error: Neither system 'gradle' nor './gradlew' found. Install gradle with: pkg install gradle" >&2
  exit 1
fi

echo "Building debug APK with:"
echo "  Gradle: ${GRADLE_CMD[*]}"
echo "  AAPT2 : $AAPT2_BIN"
echo "  Heap  : -Xmx1536m (--no-daemon)"

exec "${GRADLE_CMD[@]}" assembleDebug \
  --no-daemon \
  -Dorg.gradle.jvmargs="-Xmx1536m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8" \
  -Pandroid.aapt2FromMavenOverride="$AAPT2_BIN" \
  "$@"
