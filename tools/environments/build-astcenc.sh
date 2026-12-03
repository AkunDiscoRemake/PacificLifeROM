#!/usr/bin/env bash
# Builds ARM's open-source ASTC encoder (Apache-2.0) from SOURCE into ~/pacific-env/bin/astcenc.
# Needs cmake + a C++ compiler. Source comes from GitHub (git, falling back to the branch tarball); it is compiled here,
# never a third-party prebuilt binary. The commit/hash actually built is printed so the result is traceable.
set -euo pipefail
D="$HOME/pacific-env/astc-encoder-src"
mkdir -p "$HOME/pacific-env"
if [ ! -f "$D/CMakeLists.txt" ]; then
  rm -rf "$D"
  if ! git clone -q --depth 1 https://github.com/ARM-software/astc-encoder.git "$D" 2>/dev/null; then
    echo "git clone failed; falling back to the branch tarball"
    rm -rf "$D"; mkdir -p "$D"
    curl -4 -fsSL --retry 4 --retry-delay 3 -o "$HOME/pacific-env/astc-src.tgz" \
      https://github.com/ARM-software/astc-encoder/archive/refs/heads/main.tar.gz
    tar -xzf "$HOME/pacific-env/astc-src.tgz" -C "$D" --strip-components=1
    echo "source tarball sha256: $(sha256sum "$HOME/pacific-env/astc-src.tgz" | cut -d' ' -f1)"
  fi
fi
cd "$D"
[ -d .git ] && git log -1 --format='source: astc-encoder %h %cs' || true
grep -m1 -E 'VERSION' CMakeLists.txt || true
mkdir -p build && cd build
cmake -DCMAKE_BUILD_TYPE=Release -DASTCENC_ISA_SSE41=ON -DASTCENC_CLI=ON .. >/dev/null
make -j"$(nproc)" 2>&1 | tail -2
BIN="$(find "$D/build" -name 'astcenc-sse4.1' -type f | head -1)"
[ -n "$BIN" ] || { echo "build produced no astcenc-sse4.1" >&2; exit 1; }
mkdir -p "$HOME/pacific-env/bin"; cp "$BIN" "$HOME/pacific-env/bin/astcenc"
"$HOME/pacific-env/bin/astcenc" -version 2>&1 | head -2
