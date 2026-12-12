#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
version=1.81.2
mkdir -p .tools/filament app/src/main/assets/ibl
# Remove previous generated files so discovery is unambiguous.
find app/src/main/assets/ibl -mindepth 1 -maxdepth 1 -exec rm -rf -- {} +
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
# cmgen deploy creates a subdirectory named after the source HDR.
# Find its real output, then normalize the asset path used by Android.
output_dir=app/src/main/assets/ibl
echo "Generated IBL files:"
find "$output_dir" -type f -printf '%p (%s bytes)\n'
mapfile -t ibls < <(find "$output_dir" -type f -name '*_ibl.ktx' | sort)
if [[ ${#ibls[@]} -ne 1 ]]; then
  echo "::error::Expected exactly one generated IBL KTX, found ${#ibls[@]}"
  exit 1
fi
target="$output_dir/studio_ibl.ktx"
if [[ "${ibls[0]}" != "$target" ]]; then
  cp "${ibls[0]}" "$target"
fi
python3 - "$target" <<'PY'
import pathlib, struct, sys
p = pathlib.Path(sys.argv[1])
data = p.read_bytes()
assert data[:12] == bytes.fromhex('ab4b5458203131bb0d0a1a0a'), 'Invalid KTX1 header'
assert len(data) > 64, 'Empty KTX payload'
fields = struct.unpack_from('<13I', data, 12)
assert fields[10] == 6, 'IBL is not a cubemap'
print(f'Validated {p}: {len(data)} bytes, {fields[6]} x {fields[7]}, {fields[11]} mip levels')
PY
# Keep only the normalized IBL; Phase 1 uses a solid-color skybox.
find "$output_dir" -mindepth 1 -maxdepth 1 ! -name studio_ibl.ktx -exec rm -rf -- {} +
