#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --release 17 -d "$out" app/src/main/java/com/example/updaterblock/UpdatePolicy.java tests/PolicyTest.java
java -ea -cp "$out" com.example.updaterblock.PolicyTest
