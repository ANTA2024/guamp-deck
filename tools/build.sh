#!/usr/bin/env bash
# Gradle-free build of GUAMP//DECK: aapt2 + javac + d8 + zipalign + apksigner.
# Usage:  ANDROID_SDK=/path/to/sdk tools/build.sh
# Optional env: VERSION (default 0.7.0-os-s2), VERSION_CODE (default 16), BUILD_TOOLS (default 35.0.0), PLATFORM (default 30),
#   KEYSTORE + KS_PASS (your own keystore; if unset a throwaway DEBUG key is generated in keys/).
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SDK:?Set ANDROID_SDK to your Android SDK path}"
BT="$ANDROID_SDK/build-tools/${BUILD_TOOLS:-35.0.0}"; AJ="$ANDROID_SDK/platforms/android-${PLATFORM:-30}/android.jar"
VER="${VERSION:-0.7.0-os-s2}"; CODE="${VERSION_CODE:-16}"
EXE=""; BAT=""; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) EXE=".exe"; BAT=".bat";; esac
[ -f "$AJ" ] || { echo "Missing $AJ (install platform android-${PLATFORM:-30})"; exit 1; }
rm -rf build && mkdir -p build/classes build/gen out keys
# Optional public variant with another application ID (e.g. APP_ID=io.github.anta2024.guampdeck). Java packages stay
# app.guamp.deck; only the manifest package and the FileProvider authority are renamed, so it can be installed side by side.
SRC=app/src; RENAME=""
if [ -n "${APP_ID:-}" ] && [ "$APP_ID" != "app.guamp.deck" ]; then
  mkdir -p build/appsrc && cp -r app/src/. build/appsrc/ && SRC=build/appsrc; RENAME="--rename-manifest-package $APP_ID"
  sed -i "s/app\.guamp\.deck\.files/$APP_ID.files/g; s/app.guamp.deck.files/$APP_ID.files/g" build/appsrc/main/AndroidManifest.xml build/appsrc/main/java/app/guamp/deck/FileProv.java
  # aapt2 does not expand android:targetActivity when renaming the package
  sed -i 's/android:targetActivity="\.MainActivity"/android:targetActivity="app.guamp.deck.MainActivity"/' build/appsrc/main/AndroidManifest.xml
fi
KS="${KEYSTORE:-keys/guamp-debug.jks}"; export PW="${KS_PASS:-android}"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$PW" -keypass "$PW" \
    -alias guamp -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=GUAMP DECK debug" >/dev/null 2>&1
fi
"$BT/aapt2$EXE" compile --dir "$SRC/main/res" -o build/res.zip
"$BT/aapt2$EXE" link -o build/base.apk -I "$AJ" --manifest "$SRC/main/AndroidManifest.xml" $RENAME \
  --min-sdk-version 24 --target-sdk-version 30 --version-code "$CODE" --version-name "$VER" -R build/res.zip --java build/gen
javac --release 8 -g:none -Xlint:-options -classpath "$AJ" -d build/classes $(find "$SRC" build/gen -name '*.java')
"$BT/d8$BAT" --lib "$AJ" --min-api 24 --release --output build $(find build/classes -name '*.class')
(cd build && jar uf base.apk classes.dex)
# Optional on-device LLM engine (docs/INTELLIGENCE.md): packaged only if you built it yourself.
if [ -f native/arm64-v8a/libllama_server.so ]; then
  mkdir -p build/lib/arm64-v8a && cp native/arm64-v8a/libllama_server.so build/lib/arm64-v8a/
  (cd build && jar uf base.apk lib/arm64-v8a/libllama_server.so)
fi
"$BT/zipalign$EXE" -f -p 4 build/base.apk build/aligned.apk
"$BT/apksigner$BAT" sign --ks "$KS" --ks-pass env:PW --key-pass env:PW --out out/guamp-deck.apk build/aligned.apk
ls -l out/guamp-deck.apk
sha256sum out/guamp-deck.apk 2>/dev/null || true
