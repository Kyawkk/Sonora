#!/usr/bin/env bash
# Builds an UNSIGNED Sonora .ipa for sideloading with AltStore or Sideloadly (they sign it with the
# installer's own Apple ID). Output: iosApp/build/Sonora-<version>.ipa
# Usage: cd iosApp && ./scripts/build-ipa.sh
set -euo pipefail
cd "$(dirname "$0")/.."

command -v xcodegen >/dev/null || { echo "Install XcodeGen first: brew install xcodegen"; exit 1; }
xcodegen generate

VERSION=$(grep -o 'APP_VERSION = "[^"]*"' ../shared/src/commonMain/kotlin/com/kyawzinlinn/sonora/di/SharedDataModule.kt | cut -d'"' -f2)
OUT="build"
rm -rf "$OUT/derived" "$OUT/Payload"
mkdir -p "$OUT"

xcodebuild \
  -project Sonora.xcodeproj \
  -scheme Sonora \
  -configuration Release \
  -sdk iphoneos \
  -destination 'generic/platform=iOS' \
  -derivedDataPath "$OUT/derived" \
  CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY="" DEVELOPMENT_TEAM="" \
  build

APP="$OUT/derived/Build/Products/Release-iphoneos/Sonora.app"
[ -d "$APP" ] || { echo "Build output not found: $APP"; exit 1; }

mkdir -p "$OUT/Payload"
cp -R "$APP" "$OUT/Payload/"
IPA="$OUT/Sonora-$VERSION.ipa"
rm -f "$IPA"
(cd "$OUT" && zip -qry9 "Sonora-$VERSION.ipa" Payload)
rm -rf "$OUT/Payload"
echo "Done: iosApp/$IPA"
echo "Attach it to the GitHub release for v$VERSION."
