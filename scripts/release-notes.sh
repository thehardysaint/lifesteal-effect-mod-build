#!/usr/bin/env bash
# Builds the release-notes body for a version from changelogs/v<version>.md.
#
#   ./scripts/release-notes.sh 1.2.5 [output-file] [ref]
#
# The body is the per-release changelog verbatim (it already starts with the
# yellow fun line) plus a footer linking to that exact file on GitHub at the
# release tag. Writes to build/release-notes-v<version>.md by default and prints
# the result, so the same text can be pasted into CurseForge/Modrinth.
set -euo pipefail

version="${1:?usage: release-notes.sh <version> [output-file] [ref]}"
version="${version#v}"
notes="changelogs/v${version}.md"

if [ ! -s "$notes" ]; then
  echo "::error::missing $notes — every release needs a changelog file before it can be published" >&2
  exit 1
fi

# <ref> defaults to the release tag; pass "main" to point at the current branch
# when backfilling changelogs for releases that predate changelogs/.
ref="${3:-v${version}}"
repo="${GITHUB_REPOSITORY:-thehardysaint/lifesteal-effect-mod-build}"
url="https://github.com/${repo}/blob/${ref}/changelogs/v${version}.md"
out="${2:-build/release-notes-v${version}.md}"

mkdir -p "$(dirname "$out")"
{
  cat "$notes"
  printf '\n---\n\n'
  printf '📄 **Full changelog for this release:** [`changelogs/v%s.md`](%s) — kept in the repository alongside every previous release.\n' "$version" "$url"
} > "$out"

cat "$out"
