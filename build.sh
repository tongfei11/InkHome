#!/bin/bash
set -eu
sdk=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
export PATH="$sdk/build-tools/35.0.0:$PATH"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p out/classes
javac --release 8 -encoding UTF-8 -cp "$jar" -d out/classes Home.java
d8 --min-api 28 --lib "$jar" --output out out/classes/cn/tung/inkhome/*.class
aapt package -f -M AndroidManifest.xml -A assets -I "$jar" -F out/base.apk
cd out
aapt add base.apk classes.dex
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks ~/.android/debug.keystore --ks-pass pass:android --out InkHome.apk aligned.apk
apksigner verify InkHome.apk
