#!/usr/bin/env bash
set -euo pipefail
# Fetch the distribution and its published digest from the same official host, then
# verify. This avoids depending on an unverifiable gradle-wrapper.jar checksum.
url='https://services.gradle.org/distributions/gradle-9.5.0-bin.zip'
curl --fail --silent --show-error --location --retry 3 --max-time 300 \
  "$url" --output "$RUNNER_TEMP/gradle.zip"
curl --fail --silent --show-error --location --retry 3 --max-time 60 \
  "$url.sha256" --output "$RUNNER_TEMP/gradle.zip.sha256"
expected=$(tr -d ' \r\n' < "$RUNNER_TEMP/gradle.zip.sha256")
test ${#expected} -eq 64
actual=$(sha256sum "$RUNNER_TEMP/gradle.zip" | cut -d' ' -f1)
if [ "$actual" != "$expected" ]; then
  echo "Gradle zip digest mismatch: $actual != $expected" >&2
  exit 1
fi
echo "gradle-9.5.0-bin.zip sha256=$actual (matches published digest)"
unzip -q "$RUNNER_TEMP/gradle.zip" -d "$RUNNER_TEMP"
echo "GRADLE_BIN=$RUNNER_TEMP/gradle-9.5.0/bin" >> "$GITHUB_ENV"
"$RUNNER_TEMP/gradle-9.5.0/bin/gradle" --version
