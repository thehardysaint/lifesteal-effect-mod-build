#!/usr/bin/env bash
# Builds the Lifesteal Effect jars for all three loaders.
# Outputs:
#   forge/build/libs/lifesteal-<version>.jar
#   neoforge/build/libs/lifesteal-<version>.jar
#   fabric/build/libs/lifesteal-<version>.jar
set -euo pipefail
cd "$(dirname "$0")"

VERSION="$(grep -E '^mod_version=' gradle.properties | cut -d= -f2 | tr -d '[:space:]')"
echo "Building Lifesteal Effect ${VERSION} for forge, neoforge and fabric..."

for loader in forge neoforge fabric; do
  echo
  echo "=== ${loader} ==="
  ./gradlew -p "${loader}" build --stacktrace
  ./scripts/verify-jar.sh "${loader}/build/libs/lifesteal-${VERSION}.jar" "${loader}" "${VERSION}"
done

echo
echo "All three jars built and verified:"
ls -l forge/build/libs/*.jar neoforge/build/libs/*.jar fabric/build/libs/*.jar
