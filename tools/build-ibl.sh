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
# Filament 1.81.2 Linux tools require GLIBC 2.43. Keep the Android
# build on Ubuntu 24.04, and isolate cmgen in Ubuntu 26.04 on CI.
args=(--format=ktx --size=128 --deploy=app/src/main/assets/ibl .tools/studio.hdr)
if [[ "${GITHUB_ACTIONS:-false}" == "true" || "${HYDRAULIC_CMGEN_CONTAINER:-0}" == "1" ]]; then
  docker run --rm --platform linux/amd64 \
    --mount "type=bind,source=$PWD,target=/work" --workdir /work \
    ubuntu:26.04 bash -euc '
      export DEBIAN_FRONTEND=noninteractive
      apt-get update -qq
      apt-get install -y --no-install-recommends libstdc++6 libgcc-s1 libgomp1 libatomic1
      getconf GNU_LIBC_VERSION
      ldd "$1"
      exec "$@"
    ' bash "$cmgen" "${args[@]}"
else
  "$cmgen" "${args[@]}"
fi
test -s app/src/main/assets/ibl/studio_ibl.ktx
