#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
if [[ ! -f "$ROOT/gradle/wrapper/gradle-wrapper.jar" || ! -f "$ROOT/gradlew" ]]; then
  echo "Gradle Wrapper is not generated yet. Run: bash scripts/setup-gradle-wrapper.sh" >&2
  exit 2
fi
cd "$ROOT"
./gradlew --no-daemon assembleDebug
printf '\nDebug APK (if build succeeds): %s\n' "$ROOT/app/build/outputs/apk/debug/app-debug.apk"
