#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
javac -d "$out" \
  src/lab/ayah/hairjournal/AutoCaptureGate.java \
  src/lab/ayah/hairjournal/CrownCaptureGate.java \
  tests/AutoCaptureGateTest.java tests/CrownCaptureGateTest.java
java -cp "$out" lab.ayah.hairjournal.AutoCaptureGateTest
java -cp "$out" lab.ayah.hairjournal.CrownCaptureGateTest
