#!/usr/bin/env bash
# SDK-only alternative to Gradle. Usage: ANDROID_HOME=/path JAVA_HOME=/path ./scripts/build-apk.sh
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK}"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17+}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/35.0.0"
ANDROID="$ANDROID_HOME/platforms/android-35/android.jar"
AAR="$PWD/app/libs/sherpa-onnx-2.0.4.aar"
KOTLIN="$PWD/app/libs/kotlin-stdlib-1.9.24.jar"
B="$PWD/build/sdk"
mkdir -p "$B"/{classes,dex,generated,lib/arm64-v8a}
test -s "$AAR"; test -s "$KOTLIN"
for f in encoder.int8.onnx decoder.int8.onnx joiner.int8.onnx tokens.txt; do
  test -s "app/src/main/assets/model/$f"
done
unzip -p "$AAR" classes.jar > "$B/sherpa.jar"
"$BT/aapt2" compile --dir app/src/main/res -o "$B/res.zip"
sed 's/<manifest xmlns:android=/<manifest package="com.invar.voiceivrit" xmlns:android=/' app/src/main/AndroidManifest.xml > "$B/AndroidManifest.xml"
"$BT/aapt2" link -I "$ANDROID" --manifest "$B/AndroidManifest.xml" --java "$B/generated" \
  --min-sdk-version 26 --target-sdk-version 35 --version-code 1 --version-name 0.1.0 \
  -A app/src/main/assets -0 onnx -o "$B/base.apk" "$B/res.zip"
javac -encoding UTF-8 -source 17 -target 17 -classpath "$ANDROID:$B/sherpa.jar:$KOTLIN" \
  -d "$B/classes" $(find app/src/main/java "$B/generated" -name '*.java')
jar cf "$B/app.jar" -C "$B/classes" .
"$BT/d8" --release --min-api 26 --lib "$ANDROID" --output "$B/dex" \
  "$B/app.jar" "$B/sherpa.jar" "$KOTLIN"
unzip -p "$AAR" jni/arm64-v8a/libsherpa-onnx-jni.so > "$B/lib/arm64-v8a/libsherpa-onnx-jni.so"
unzip -p "$AAR" jni/arm64-v8a/libonnxruntime.so > "$B/lib/arm64-v8a/libonnxruntime.so"
unzip -p "$AAR" jni/arm64-v8a/libsherpa-onnx-c-api.so > "$B/lib/arm64-v8a/libsherpa-onnx-c-api.so"
unzip -p "$AAR" jni/arm64-v8a/libsherpa-onnx-cxx-api.so > "$B/lib/arm64-v8a/libsherpa-onnx-cxx-api.so"
cp "$B/base.apk" "$B/unsigned.apk"
(cd "$B/dex" && zip -q "$B/unsigned.apk" classes*.dex)
(cd "$B" && zip -q -r "$B/unsigned.apk" lib)
"$BT/zipalign" -f 4 "$B/unsigned.apk" "$B/aligned.apk"
mkdir -p "${HOME}/.android"
KEY="${HOME}/.android/debug.keystore"
if [ ! -f "$KEY" ]; then
  keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Android Debug,O=Android,C=US'
fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey \
  --out "$B/VoiceIvrit-0.1.0-arm64.apk" "$B/aligned.apk"
"$BT/apksigner" verify --verbose "$B/VoiceIvrit-0.1.0-arm64.apk"
"$BT/aapt" dump badging "$B/VoiceIvrit-0.1.0-arm64.apk"
