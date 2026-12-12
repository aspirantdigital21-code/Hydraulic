#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
version=1.81.2
mkdir -p .tools/filament app/src/main/assets/ibl
if [[ ! -f .tools/filament-release.tgz ]]; then
  curl --fail --location --retry 3 "https://github.com/google/filament/releases/download/v${version}/filament-v${version}-linux.tgz" -o .tools/filament-release.tgz
fi
tar -xzf .tools/filament-release.tgz -C .tools/filament
cmgen=$(find .tools/filament -type f -name cmgen -print -quit)
[[ -n "$cmgen" ]] || { echo 'cmgen missing'; exit 1; }
python3 tools/generate_studio.py .tools/studio.hdr
"$cmgen" --format=ktx --size=128 --deploy=app/src/main/assets/ibl .tools/studio.hdr
test -s app/src/main/assets/ibl/studio_ibl.ktx
