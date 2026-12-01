#!/usr/bin/env sh
# Standard Gradle 8.8 wrapper bootstrapper for the Lifesteal Effect mod.
# Downloads Gradle once into ~/.gradle/manual and reuses it thereafter.
set -eu
GRADLE_VERSION=8.8
GRADLE_BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/manual"
GRADLE_HOME="$GRADLE_BASE/gradle-$GRADLE_VERSION"
if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  mkdir -p "$GRADLE_BASE"
  ZIP="$GRADLE_BASE/gradle-$GRADLE_VERSION-bin.zip"
  echo "Gradle $GRADLE_VERSION not found. Downloading it now..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -O "$ZIP"
  else
    echo "curl or wget is required to bootstrap Gradle." >&2
    exit 1
  fi
  unzip -oq "$ZIP" -d "$GRADLE_BASE"
fi
exec "$GRADLE_HOME/bin/gradle" "$@"
