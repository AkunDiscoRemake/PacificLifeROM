#!/usr/bin/env bash
# Builds ARM's open-source ASTC encoder (Apache-2.0) from source into ~/pacific-env/astcenc. Needs cmake + a C++ compiler.
set -euo pipefail
D="$HOME/pacific-env/astc-encoder-src"
mkdir -p "$HOME/pacific-env"
[ -d "$D/.git" ] || git clone -q --depth 1 https://github.com/ARM-software/astc-encoder.git "$D"
cd "$D"
git log -1 --format='source: astc-encoder %h %cs'
mkdir -p build && cd build
cmake -DCMAKE_BUILD_TYPE=Release -DASTCENC_ISA_SSE41=ON -DASTCENC_CLI=ON .. >/dev/null
make -j"$(nproc)" 2>&1 | tail -2
BIN="$(find "$D/build" -name 'astcenc-sse4.1' -type f | head -1)"
mkdir -p "$HOME/pacific-env/bin"; cp "$BIN" "$HOME/pacific-env/bin/astcenc"
"$HOME/pacific-env/bin/astcenc" -version | head -2
