#!/usr/bin/env bash
# Source inside WSL before running upstream scripts. Created by tools/setup-wsl.sh.
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64   # the pipeline was not tested with JDK 25
export ANDROID_HOME="$HOME/pacific-env/sdk"
export PATH="$HOME/pacific-env/venv/bin:$JAVA_HOME/bin:$PATH"
# The Windows-side unlock package. Passing the zip explicitly avoids any download.
export OCULUS_ZIP="/mnt/c/Users/ls791/Downloads/Oculus_Go_SW_Unlock_v1/Oculus_Go_SW_Unlock_v1/unlocked_build.zip"
