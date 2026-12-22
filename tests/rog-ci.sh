#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."

# Never run this as root or the human owner's host account.
if [[ "$(id -un)" != android-lab ]]; then
  echo "Rootline ROG CI must run under the android-lab account." >&2
  exit 1
fi
export ANDROID_HOME="$HOME/ayah-android-lab/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_USER_HOME="$HOME/ayah-android-lab/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
adb="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"
test -f "$ANDROID_HOME/platforms/android-35/android.jar"
test -x "$ANDROID_HOME/build-tools/35.0.0/aapt2"
test -x "$adb"
test -x "$emulator"
command -v javac >/dev/null
command -v java >/dev/null
command -v python3 >/dev/null

work="$(mktemp -d)"
emu_pid=""
serial=emulator-5580
cleanup() {
  if [[ -n "$emu_pid" ]] && kill -0 "$emu_pid" 2>/dev/null; then
    if "$adb" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | grep -qx 'AyahLab'; then
      "$adb" -s "$serial" emu kill >/dev/null 2>&1 || true
    fi
    kill "$emu_pid" 2>/dev/null || true
    wait "$emu_pid" 2>/dev/null || true
  fi
  [[ -d "$work" && "$work" == */tmp.* ]] && rm -rf -- "$work" || true
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

mkdir -p "$work/classes" "$work/app"
javac -d "$work/classes" \
  src/lab/ayah/hairjournal/AutoCaptureGate.java \
  src/lab/ayah/hairjournal/CrownCaptureGate.java \
  tests/AutoCaptureGateTest.java tests/CrownCaptureGateTest.java
java -cp "$work/classes" lab.ayah.hairjournal.AutoCaptureGateTest
java -cp "$work/classes" lab.ayah.hairjournal.CrownCaptureGateTest

# Build a test-only application ID with a disposable key. No phone/user app is touched.
cp -r src res AndroidManifest.xml build.sh "$work/app/"
(
  cd "$work/app"
  python3 - <<'PY'
from pathlib import Path
manifest = Path("AndroidManifest.xml")
text = manifest.read_text()
assert 'package="lab.ayah.hairjournal"' in text
text = text.replace('package="lab.ayah.hairjournal"', 'package="lab.ayah.hairjournal.rogci"', 1)
for cls in ("ScalpCameraActivity", "MainActivity"):
    text = text.replace('android:name=".' + cls + '"', 'android:name="lab.ayah.hairjournal.' + cls + '"')
manifest.write_text(text.replace('android:label="Rootline"', 'android:label="Rootline CI"'))
build = Path("build.sh")
text = build.read_text()
assert 'link -I' in text
build.write_text(text.replace('link -I', 'link --custom-package lab.ayah.hairjournal -I', 1))
PY
  export ROOTLINE_DEBUG_KEY="$work/disposable-ci.p12"
  export ROOTLINE_REQUIRE_EXISTING_KEY=0
  bash build.sh
)
apk="$work/app/build/public/Rootline-Android-Prototype.apk"
test -s "$apk"

# Start a read-only, isolated emulator on a dedicated port and shut down only that instance.
if "$adb" devices | grep -q "^${serial}[[:space:]]" || ss -H -ltn | awk '{print $4}' | grep -Eq ':(5580|5581)$'; then
  echo "Existing process on dedicated CI emulator port; no devices were changed." >&2
  exit 1
fi
"$emulator" -list-avds | grep -qx AyahLab
"$emulator" -avd AyahLab -port 5580 -cores 2 -memory 3072 -accel on \
  -read-only -no-snapshot -no-window -no-audio -no-boot-anim \
  -gpu swiftshader -feature -Vulkan >"$work/emulator.log" 2>&1 &
emu_pid=$!
booted=0
for ((i=0;i<150;i++)); do
  if ! kill -0 "$emu_pid" 2>/dev/null; then
    echo "CI emulator exited during boot." >&2
    exit 1
  fi
  if [[ "$("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then
    booted=1; break
  fi
  sleep 2
done
test "$booted" = 1
"$adb" -s "$serial" emu avd name | tr -d '\r' | grep -qx AyahLab
test "$("$adb" -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r')" = 1
pkg=lab.ayah.hairjournal.rogci
"$adb" -s "$serial" install -r "$apk"
"$adb" -s "$serial" shell am start -W -n "$pkg/lab.ayah.hairjournal.MainActivity" | tee "$work/launch.txt"
grep -q 'Status: ok' "$work/launch.txt"
sleep 2
"$adb" -s "$serial" shell pidof "$pkg" | grep -q '[0-9]'
echo "PASS: capture logic, APK build/signature, and on-emulator install and launch."
