#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
EXPECTED_GRADLE="8.9"
EXPECTED_WRAPPER_SHA256="498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17"

if ! command -v gradle >/dev/null 2>&1; then
  echo "ERROR: Gradle ${EXPECTED_GRADLE} is required to generate the official wrapper." >&2
  echo "Install Gradle ${EXPECTED_GRADLE}, then rerun this script." >&2
  exit 1
fi

VERSION_LINE="$(gradle --version | awk '/^Gradle / { print $2; exit }')"
if [[ "$VERSION_LINE" != "$EXPECTED_GRADLE" ]]; then
  echo "ERROR: Found Gradle '${VERSION_LINE:-unknown}', expected ${EXPECTED_GRADLE}." >&2
  echo "Use Gradle ${EXPECTED_GRADLE} so the generated wrapper JAR can be checked against the official checksum." >&2
  exit 1
fi

cd "$ROOT"
gradle wrapper --gradle-version "$EXPECTED_GRADLE" --distribution-type bin

PROPERTIES="$ROOT/gradle/wrapper/gradle-wrapper.properties"
EXPECTED_DISTRIBUTION_SHA256="d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab"
if ! grep -q "^distributionSha256Sum=$EXPECTED_DISTRIBUTION_SHA256$" "$PROPERTIES"; then
  if grep -q '^distributionSha256Sum=' "$PROPERTIES"; then
    echo "ERROR: Gradle Wrapper task changed the pinned distribution checksum." >&2
    exit 1
  fi
  printf '\ndistributionSha256Sum=%s\n' "$EXPECTED_DISTRIBUTION_SHA256" >> "$PROPERTIES"
fi

WRAPPER_JAR="$ROOT/gradle/wrapper/gradle-wrapper.jar"
if [[ ! -f "$WRAPPER_JAR" ]]; then
  echo "ERROR: Gradle did not generate gradle/wrapper/gradle-wrapper.jar." >&2
  exit 1
fi
ACTUAL="$(sha256sum "$WRAPPER_JAR" | awk '{print $1}')"
if [[ "$ACTUAL" != "$EXPECTED_WRAPPER_SHA256" ]]; then
  echo "ERROR: Wrapper JAR checksum mismatch." >&2
  echo "Expected: $EXPECTED_WRAPPER_SHA256" >&2
  echo "Actual:   $ACTUAL" >&2
  echo "Do not execute this wrapper until its provenance is verified." >&2
  exit 1
fi

echo "PASS: Gradle Wrapper generated and official JAR SHA-256 verified."
echo "Next: ./gradlew --version && ./gradlew assembleDebug"
