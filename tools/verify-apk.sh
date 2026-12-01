#!/usr/bin/env bash
# Integrity + reproducibility check. Usage: ANDROID_SDK=... tools/verify-apk.sh
# Builds twice and compares classes.dex, resources.arsc and AndroidManifest.xml (the signed APK itself differs by zip timestamps/signature).
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SDK:?}"; BT="$ANDROID_SDK/build-tools/${BUILD_TOOLS:-35.0.0}"
EXE=""; BAT=""; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) EXE=".exe"; BAT=".bat";; esac
h() { for f in classes.dex resources.arsc AndroidManifest.xml; do unzip -p "$1" "$f" | sha256sum | cut -d' ' -f1; done; }
bash tools/build.sh >/dev/null; cp out/guamp-deck.apk /tmp/a1.apk
"$BT/apksigner$BAT" verify /tmp/a1.apk
unzip -tq /tmp/a1.apk
"$BT/aapt2$EXE" dump badging /tmp/a1.apk | grep -q "package: name='app.guamp.deck' versionCode='${VERSION_CODE:-16}' versionName='${VERSION:-0.7.0-os-s2}'"
if unzip -l /tmp/a1.apk | grep -q 'lib/'; then echo "unexpected native libs in APK"; exit 1; fi
h /tmp/a1.apk > /tmp/h1
bash tools/build.sh >/dev/null; cp out/guamp-deck.apk /tmp/a2.apk
h /tmp/a2.apk > /tmp/h2
diff /tmp/h1 /tmp/h2 && echo "reproducible: dex/resources/manifest identical across two builds"
echo "APK integrity OK"
