#!/usr/bin/env bash
# One-time: makes the signing key and keystore.properties (both gitignored).
# Keep pastaloader.jks safe: every future update has to be signed with the same key.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -e pastaloader.jks ] && { echo "pastaloader.jks already exists; not overwriting."; exit 1; }
read -rsp "Choose a keystore password: " pw; echo
keytool -genkeypair -v -keystore pastaloader.jks -alias pastaloader -keyalg RSA -keysize 4096 -validity 36500 \
  -storepass "$pw" -keypass "$pw" -dname "CN=PastaLoader"
cat > keystore.properties <<PROPS
storeFile=pastaloader.jks
storePassword=$pw
keyAlias=pastaloader
PROPS
echo "Done. Back up pastaloader.jks somewhere safe."
