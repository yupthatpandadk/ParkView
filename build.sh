#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:?}"
tools="$sdk/build-tools/35.0.0"
car="$sdk/platforms/android-35/optional/android.car.jar"
jar="$sdk/platforms/android-35/android.jar"
tmp=$(mktemp -d)
mkdir "$tmp/classes"
"$tools/aapt2" compile --dir res -o "$tmp/res.zip"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o "$tmp/base.apk" "$tmp/res.zip"
javac -source 8 -target 8 -bootclasspath "$jar:$car:$tools/core-lambda-stubs.jar" -d "$tmp/classes" Viewer.java Dashboard.java Request.java Motion.java Library.java
"$tools/d8" --min-api 26 --lib "$jar" --lib "$car" --output "$tmp" "$tmp"/classes/dev/parkview/viewer/*.class
zip -j "$tmp/base.apk" "$tmp/classes.dex"
"$tools/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
"$tools/apksigner" sign --ks "${KEYSTORE:?}" --ks-pass env:STOREPASS --out ParkView.apk "$tmp/aligned.apk"
"$tools/apksigner" verify --verbose ParkView.apk
