#!/usr/bin/env bash
# Writes the source archive that is attached to a release and kept in sources/.
#
#   ./scripts/package-source.sh <version> [ref] [output-zip]
#
# The archive is produced with `git archive`, so it contains exactly the files
# tracked at <ref> (HEAD by default) and nothing from build/, run/ or .gradle/.
# Paths marked export-ignore in .gitattributes — earlier source zips among them
# — are left out, which keeps the archive from growing by its own past copies.
#
# Default output is sources/lifesteal-effect-<version>-source.zip, the file the
# repository keeps for each release. CI passes a temporary path instead so it
# can compare the tag's archive against the stored copy.
set -euo pipefail

version="${1:?usage: package-source.sh <version> [ref] [output-zip]}"
version="${version#v}"
ref="${2:-HEAD}"
out="${3:-sources/lifesteal-effect-${version}-source.zip}"

mkdir -p "$(dirname "${out}")"

git archive \
  --format=zip \
  --prefix="lifesteal-effect-${version}/" \
  --output="${out}" \
  "${ref}"

bytes="$(wc -c < "${out}" | tr -d '[:space:]')"
echo "wrote ${out} (${bytes} bytes, from ${ref})"
