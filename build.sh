#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK directory}"
: "${STOIC_KEYSTORE:?Set STOIC_KEYSTORE to your APK signing keystore path}"
tools="$ANDROID_HOME/build-tools/35.0.0"
platform="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p build/{gen,classes,dex}
"$tools/aapt2" compile --dir res -o build/resources.zip
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml --java build/gen \
    --no-compress-regex '.*\.ogg' -o build/resources.apk build/resources.zip
mapfile -t sources < <(find src build/gen -name '*.java')
javac --release 8 -classpath "$platform" -d build/classes "${sources[@]}"
mapfile -t classes < <(find build/classes -name '*.class')
"$tools/d8" --min-api 26 --lib "$platform" --output build/dex "${classes[@]}"
zip -j build/resources.apk build/dex/classes.dex
"$tools/zipalign" -f 4 build/resources.apk build/aligned.apk
"$tools/apksigner" sign --ks "$STOIC_KEYSTORE" --out build/Stoic-Dawn.apk build/aligned.apk
"$tools/apksigner" verify --verbose build/Stoic-Dawn.apk
