#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
sdk="$(realpath -m "$sdk")"
bt="${ROOTLINE_BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
platform="${ROOTLINE_ANDROID_JAR:-$sdk/platforms/android-35/android.jar}"
jar="${ROOTLINE_ECJ:-}"
out="$PWD/build"
mkdir -p "$out/gen" "$out/classes" "$out/public"
work=$(mktemp -d "$out/work.XXXXXX")
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work/gen" "$work/classes" "$work/dex"
"$bt/aapt2" compile --dir res -o "$work/resources.zip"
"$bt/aapt2" link -I "$platform" --manifest AndroidManifest.xml --java "$work/gen" -o "$work/base.apk" "$work/resources.zip"
mapfile -t src < <(find src "$work/gen" -name '*.java')
if [[ -n "$jar" ]]; then
 java -jar "$jar" -source 1.8 -target 1.8 -proc:none -warn:none -cp "$platform" -d "$work/classes" "${src[@]}"
else
 javac -source 8 -target 8 -proc:none -cp "$platform" -d "$work/classes" "${src[@]}"
fi
mapfile -t classes < <(find "$work/classes" -name '*.class')
"$bt/d8" --min-api 23 --lib "$platform" --output "$work/dex" "${classes[@]}"
cp "$work/base.apk" "$work/unsigned.apk"
if command -v zip >/dev/null 2>&1; then
 (cd "$work/dex"; zip -q -0 "$work/unsigned.apk" classes*.dex)
else
 # Android lab already has Python 3; no privileged package install is needed.
 python3 - "$work" <<'PY'
from pathlib import Path
import sys
from zipfile import ZipFile, ZIP_STORED

work = Path(sys.argv[1])
dex = sorted((work / "dex").glob("classes*.dex"))
if not dex:
    raise SystemExit("No DEX files produced")
with ZipFile(work / "unsigned.apk", "a", compression=ZIP_STORED) as apk:
    for path in dex:
        apk.write(path, arcname=path.name)
PY
fi
"$bt/zipalign" -p -f 4 "$work/unsigned.apk" "$work/aligned.apk"
key="${ROOTLINE_DEBUG_KEY:-$out/rootline-debug.p12}"
if [[ "${ROOTLINE_REQUIRE_EXISTING_KEY:-0}" == 1 && ! -f "$key" ]]; then echo "Original Rootline signing key is unavailable." >&2; exit 1; fi
if [[ ! -f "$key" ]]; then
 keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias rootline-debug -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Rootline Prototype,O=Development,C=US" >/dev/null
fi
"$bt/apksigner" sign --ks "$key" --ks-key-alias rootline-debug --ks-pass pass:android --out "$work/signed.apk" "$work/aligned.apk"
"$bt/apksigner" verify --verbose "$work/signed.apk"
"$bt/zipalign" -c -p 4 "$work/signed.apk"
install -m 600 "$work/signed.apk" "$out/public/Rootline-Android-Prototype.apk"
"$bt/aapt2" dump badging "$out/public/Rootline-Android-Prototype.apk" | head -14
echo "Rootline APK ready: $out/public/Rootline-Android-Prototype.apk"
