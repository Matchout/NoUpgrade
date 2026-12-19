#!/usr/bin/env bash
set -euo pipefail
sdkmanager --install "platforms;android-37.0" "build-tools;37.0.0"
# API 37 is published only as platforms;android-37.0. Provide the plain android-37
# spelling as well so the lookup works whichever hash string the build asks for.
# Failure here is non-fatal: compileSdkMinor in the module config is the primary path.
sdk="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
if [ ! -e "$sdk/platforms/android-37" ] && [ -d "$sdk/platforms/android-37.0" ]; then
  ln -s "$sdk/platforms/android-37.0" "$sdk/platforms/android-37" \
    || echo "::warning::could not alias platforms/android-37"
fi
ls -1 "$sdk/platforms" "$sdk/build-tools"
