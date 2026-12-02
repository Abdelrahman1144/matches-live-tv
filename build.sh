#!/usr/bin/env bash
set -euo pipefail
SDK="${SDK:-$HOME/android-sdk}"
BT="$SDK/bt/android-14"
AJ="$SDK/plat/android-35/android.jar"
KS="${KEYSTORE:-$SDK/debug.jks}"
KSP="${KEYSTORE_PASSWORD:-android}"
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/cls build/dex build/gen
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml build/res.zip --java build/gen -A assets --min-sdk-version 23 --target-sdk-version 35
java -jar "$SDK/ecj.jar" -1.8 -encoding UTF-8 -cp "$AJ" -d build/cls src/com/abdo/livetv/*.java build/gen/com/abdo/livetv/R.java
"$BT/d8" --release --min-api 23 --lib "$AJ" --output build/dex $(find build/cls -name '*.class')
cd build && cp base.apk app.apk && cp dex/classes.dex . && zip -q app.apk classes.dex
"$BT/zipalign" -f 4 app.apk aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-key-alias k --ks-pass "pass:$KSP" --key-pass "pass:$KSP" --out "LiveTV-test.apk" aligned.apk
"$BT/apksigner" verify LiveTV-test.apk && ls -la LiveTV-test.apk
