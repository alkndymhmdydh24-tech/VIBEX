#!/usr/bin/env sh
set -e

GRADLE_VERSION="8.7"
WRAPPER_DIR=".gradle-wrapper"
mkdir -p "$WRAPPER_DIR"

if [ ! -f "$WRAPPER_DIR/gradle-${GRADLE_VERSION}-bin.zip" ]; then
  curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "$WRAPPER_DIR/gradle.zip"
  unzip -q "$WRAPPER_DIR/gradle.zip" -d "$WRAPPER_DIR"
fi

GRADLE_BIN=$(find "$WRAPPER_DIR" -maxdepth 3 -type f -name gradle | head -n 1)
chmod +x "$GRADLE_BIN"
exec "$GRADLE_BIN" "$@"
