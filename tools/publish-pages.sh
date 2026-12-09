#!/usr/bin/env bash
# Builds both apps, signs them with the key in keystore/, and puts them on the pages branch worktree
# (apks/ + update-modern.json + update-legacy.json). PastaLoader updates itself from those files.
# Usage: tools/publish-pages.sh <path to a checkout of the pages branch> ["release notes"]
set -euo pipefail
cd "$(dirname "$0")/.."
pages=${1:?path to the pages branch checkout}
notes=${2:-}
tools/release.sh
version=$(sed -n 's/^pastaloaderVersionName=//p' gradle.properties)
code=$(sed -n 's/^pastaloaderVersionCode=//p' gradle.properties)
mkdir -p "$pages/apks"
for tier in modern legacy; do
  T=$(python3 -c "print('$tier'.capitalize())")
  cp "dist/PastaLoader-$T.apk" "$pages/apks/PastaLoader-$T.apk"
  python3 - "$pages/update-$tier.json" "$version" "$code" "apks/PastaLoader-$T.apk" "$pages/apks/PastaLoader-$T.apk" "$notes" <<'PY'
import hashlib, json, os, sys
out, version, code, rel, path, notes = sys.argv[1:7]
data = open(path, 'rb').read()
json.dump({"version": version, "versionCode": int(code), "apk": rel,
           "sha256": hashlib.sha256(data).hexdigest(), "size": len(data), "notes": notes,
           "page": "https://rigatoni534.github.io/PastaLoader/"}, open(out, 'w'), indent=2)
open(out, 'a').write("\n")
PY
done
echo "Now commit and push the pages branch."
