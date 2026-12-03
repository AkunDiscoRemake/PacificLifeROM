#!/usr/bin/env bash
# Source this: it points the shell at the portable toolchain installed in Phase 1.
# Nothing here needs admin rights; delete C:\Users\<you>\pacific-env to uninstall it all.
export PACIFIC_ENV="${PACIFIC_ENV:-/c/Users/ls791/pacific-env}"
export JAVA_HOME="$(ls -d "$PACIFIC_ENV"/jdk/jdk-17* | head -1)"
export ANDROID_HOME="$PACIFIC_ENV/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PACIFIC_ENV/gradle-8.7/bin:$PATH"
# android/local.properties (git-ignored) must contain: sdk.dir=C:/Users/ls791/pacific-env/sdk
