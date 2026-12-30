#!/bin/bash
set -eu
sdk=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
export PATH="$sdk/build-tools/35.0.0:$PATH"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p out/classes
aapt package -f -m -J out -M AndroidManifest.xml -S res -A assets -I "$jar" -F out/base.apk
javac --release 8 -encoding UTF-8 -cp "$jar" -d out/classes Home.java Modes.java Badges.java out/cn/tung/inkhome/R.java
d8 --min-api 26 --lib "$jar" --output out out/classes/cn/tung/inkhome/*.class
cd out
aapt add base.apk classes.dex
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks ~/.android/debug.keystore --ks-pass pass:android --out InkHome.apk aligned.apk
apksigner verify InkHome.apk
