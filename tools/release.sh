#!/usr/bin/env bash
# Builds and signs both apps into dist/. Needs keystore.properties (run tools/make-keystore.sh once).
# Then upload them to a GitHub release tagged v<version>, e.g.:
#   gh release create v1.0.0 dist/PastaLoader-*.apk --title "PastaLoader v1.0.0" --generate-notes
set -euo pipefail
cd "$(dirname "$0")/.."
[ -f keystore.properties ] || [ -n "${KEYSTORE_FILE:-}" ] || { echo "No signing key: run tools/make-keystore.sh first."; exit 1; }
./gradlew --no-daemon :core:lintRelease :modern:lintRelease :legacy:lintRelease :modern:assembleRelease :legacy:assembleRelease
mkdir -p dist
cp modern/build/outputs/apk/release/modern-release.apk dist/PastaLoader-Modern.apk
cp legacy/build/outputs/apk/release/legacy-release.apk dist/PastaLoader-Legacy.apk
bt=$(ls -d "${ANDROID_HOME:?set ANDROID_HOME}"/build-tools/* | sort -V | tail -1)
for f in dist/PastaLoader-*.apk; do "$bt/apksigner" verify --print-certs "$f" | grep "SHA-256 digest"; done
sha256sum dist/PastaLoader-*.apk
