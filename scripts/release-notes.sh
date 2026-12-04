#!/usr/bin/env bash
# Print the CHANGELOG.md section for a version, used as the GitHub release notes.
# Usage: scripts/release-notes.sh <version> [changelog]
# Fails if there is no "## <version>" or "## [<version>]" heading, or the section is empty.
set -euo pipefail
version=${1:?usage: release-notes.sh <version> [changelog]}
changelog=${2:-"$(dirname "$0")/../CHANGELOG.md"}

notes=$(awk -v v="$version" '
  /^## / { found = ($2 == v || $2 == "[" v "]"); next }
  found
' "$changelog")

if [ -z "${notes//[[:space:]]/}" ]; then
  echo "No release notes for $version in $changelog: add a \"## $version\" section" >&2
  exit 1
fi
printf '%s\n' "$notes"
