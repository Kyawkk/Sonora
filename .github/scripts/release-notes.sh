#!/usr/bin/env bash
# Prints the GitHub release notes (Markdown) for a tag: what changed, the downloads, and the notice.
# Usage: .github/scripts/release-notes.sh v1.0.4 > notes.md
# "What's new" comes from .github/release-notes/<tag>.md when that file exists (write it by hand for a
# nicer changelog); otherwise it is the commit subjects since the previous tag.
set -euo pipefail
TAG="${1:?usage: release-notes.sh <tag>}"
VERSION="${TAG#v}"
REPO="${GITHUB_REPOSITORY:-Kyawkk/Sonora}"

PREV=$(git describe --tags --abbrev=0 --match 'v[0-9]*' "$TAG^" 2>/dev/null || true)

echo "## What's new"
echo
if [ -f ".github/release-notes/$TAG.md" ]; then
  cat ".github/release-notes/$TAG.md"
else
  RANGE="${PREV:+$PREV..}$TAG"
  if ! git rev-parse -q --verify "$TAG" >/dev/null; then RANGE="${PREV:+$PREV..}HEAD"; fi
  git log "$RANGE" --no-merges --pretty='- %s' | grep -viE '^- (merge|bump version|work in progress|fix duplicate import)' | head -40 || true
fi
echo
echo "## Downloads"
echo
echo "| Platform | File |"
echo "|---|---|"
echo "| Android | \`Sonora-$VERSION.apk\` (checksum: \`.apk.sha256\`) |"
echo "| iPhone / iPad | \`Sonora-$VERSION-iOS.ipa\` (sideload with AltStore or Sideloadly) |"
echo "| Mac, Apple Silicon | \`Sonora-$VERSION-macOS-AppleSilicon.dmg\` |"
echo "| Mac, Intel | \`Sonora-$VERSION-macOS-Intel.dmg\` |"
echo "| Windows | \`Sonora-$VERSION-Windows.msi\` |"
echo "| Linux | \`Sonora-$VERSION-Linux.deb\` |"
echo
echo "The desktop and iPhone builds are not code-signed. On a Mac, run \`sudo xattr -cr /Applications/Sonora.app\` once if macOS refuses to open it."
[ -n "$PREV" ] && echo "**Full changelog:** https://github.com/$REPO/compare/$PREV...$TAG" && echo
echo
echo "> Unofficial project for educational purposes. Not affiliated with, endorsed by, or sponsored by YouTube or Google. It plays music from YouTube Music without an official API, so using it may go against the YouTube Terms of Service and the rights of the artists and labels who own the music. You are responsible for how you use it."
