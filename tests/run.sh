#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
src=app/src/main/java/com/example/updaterblock
javac --release 17 -d "$out" \
  "$src/UpdatePolicy.java" "$src/HostReflection.java" \
  tests/PolicyTest.java tests/HostReflectionTest.java
java -ea -cp "$out" com.example.updaterblock.PolicyTest
java -ea -cp "$out" com.example.updaterblock.HostReflectionTest
