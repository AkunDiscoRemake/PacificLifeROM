#!/usr/bin/env bash
# Prepares the WSL2 side of the firmware pipeline (upstream open-pacific needs Linux tools).
# Everything lands in ~/pacific-env (delete that folder to undo). No root needed here;
# root-level packages (unzip, apktool, JDK 17, zipalign...) were installed once with apt.
set -euo pipefail
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
ENV="$HOME/pacific-env"
mkdir -p "$ENV/sdk/cmdline-tools"
cd "$ENV"

if [ ! -x sdk/cmdline-tools/latest/bin/sdkmanager ]; then
  curl -4 -sSL -o cmdtools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  unzip -q -o cmdtools.zip -d sdk/cmdline-tools
  rm -rf sdk/cmdline-tools/latest
  mv sdk/cmdline-tools/cmdline-tools sdk/cmdline-tools/latest
fi
yes | sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root="$ENV/sdk" --licenses >/dev/null 2>&1 || true
sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root="$ENV/sdk" "build-tools;34.0.0" "platforms;android-34" >sdk.log 2>&1 || { tail -5 sdk.log; exit 1; }

# payload_dumper unpacks the A/B OTA payload.bin from Meta's unlock zip.
[ -d venv ] || python3 -m venv venv
venv/bin/pip install -q payload_dumper 2>&1 | tail -2 || true

echo "--- build-tools:"; ls sdk/build-tools/34.0.0 | grep -E '^(d8|aapt2|zipalign|apksigner)$' || true
echo "--- payload_dumper:"; ls venv/bin | grep -i payload || echo "NOT installed"
