#!/usr/bin/env bash
# Builds and signs both apps into dist/. Needs keystore.properties (run tools/make-keystore.sh once).
# (tools/publish-pages.sh does this and puts them on the download page.)
set -euo pipefail
cd "$(dirname "$0")/.."
[ -f keystore.properties ] || [ -n "${KEYSTORE_FILE:-}" ] || { echo "No signing key: run tools/make-keystore.sh first."; exit 1; }
./gradlew --no-daemon --max-workers=2 :core:lintRelease :modern:lintRelease :legacy:lintRelease :modern:assembleRelease :legacy:assembleRelease
mkdir -p dist
cp modern/build/outputs/apk/release/modern-release.apk dist/PastaLoader-Modern.apk
cp legacy/build/outputs/apk/release/legacy-release.apk dist/PastaLoader-Legacy.apk
bt=$(ls -d "${ANDROID_HOME:?set ANDROID_HOME}"/build-tools/* | sort -V | tail -1)
for f in dist/PastaLoader-*.apk; do "$bt/apksigner" verify --print-certs "$f" | grep "SHA-256 digest"; done
sha256sum dist/PastaLoader-*.apk
