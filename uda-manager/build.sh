#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:?install Android SDK 35}"
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir -p "$out/classes"
javac --release 8 -cp "$jar" -d "$out/classes" *.java
"$bt/d8" --lib "$jar" --min-api 26 --output "$out" "$out"/classes/com/uda/filemanager/*.class
"$bt/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o "$out/base.apk"
(cd "$out" && zip -q base.apk classes.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
keytool -genkeypair -alias uda -keystore "$out/test.p12" -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=UDA Test"
"$bt/apksigner" sign --ks "$out/test.p12" --ks-pass pass:android --out UDA-File-Manager.apk "$out/aligned.apk"
"$bt/apksigner" verify --verbose UDA-File-Manager.apk
"$bt/aapt" dump badging UDA-File-Manager.apk
sha256sum UDA-File-Manager.apk > SHA256.txt
