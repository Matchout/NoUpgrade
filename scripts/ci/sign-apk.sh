#!/usr/bin/env bash
set -euo pipefail
umask 077
sigdir=$(mktemp -d "$RUNNER_TEMP/noupgrade.XXXXXX")
trap 'rm -rf "$sigdir"' EXIT
if [[ "$GITHUB_EVENT_NAME" == pull_request ]]; then
  SIGNING_BUNDLE="$(node tests/test-signing.cjs)"
fi
if [[ -z "$SIGNING_BUNDLE" || "$SIGNING_BUNDLE" != *:* ]]; then
  echo "::error::Set NOUPGRADE_SIGNING first. See docs/signing.md."
  exit 1
fi
printf '%s' "${SIGNING_BUNDLE%%:*}" | base64 -d > "$sigdir/key.der"
printf '%s' "${SIGNING_BUNDLE#*:}" | base64 -d > "$sigdir/cert.der"
unset SIGNING_BUNDLE
tools="${ANDROID_HOME:-$ANDROID_SDK_ROOT}/build-tools/37.0.0"
dir=app/build/outputs/apk/release
"$tools/apksigner" sign --key "$sigdir/key.der" --cert "$sigdir/cert.der" \
  --out "$dir/app-release.apk" "$dir/app-release-unsigned.apk"
expected=$(sha256sum "$sigdir/cert.der" | cut -d' ' -f1)
"$tools/apksigner" verify --print-certs "$dir/app-release.apk" > "$sigdir/check.txt"
grep -Fiq "certificate SHA-256 digest: $expected" "$sigdir/check.txt"
echo "Signing certificate SHA-256: $expected" >> "$GITHUB_STEP_SUMMARY"
