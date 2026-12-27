#!/bin/bash
set -euo pipefail

export JAVA_HOME=/home/user/jdk17
export PATH=$JAVA_HOME/bin:$PATH

SDK=/home/user/android-sdk
BT=$SDK/build-tools/34.0.0
ANDROID_JAR=$SDK/platforms/android-35/android.jar

ROOT=/home/user/Doubao/chats/3459637850761986/wave-wifi-android
SRC=$ROOT/app/src/main
BUILD=$ROOT/build
rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

echo "=== 1. aapt2 compile 资源 ==="
$BT/aapt2 compile --dir "$SRC/res" -o "$BUILD/compiled/res.zip"

echo "=== 2. aapt2 链接 ==="
$BT/aapt2 link \
  -I "$ANDROID_JAR" \
  --manifest "$SRC/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  --auto-add-overlay \
  -o "$BUILD/base.apk" \
  "$BUILD/compiled/res.zip"

echo "=== 3. javac 编译 ==="
: > "$BUILD/sources.txt"
find "$BUILD/gen" -name '*.java' >> "$BUILD/sources.txt"
find "$SRC/java" -name '*.java' >> "$BUILD/sources.txt"
javac -source 11 -target 11 -encoding UTF-8 \
  -cp "$ANDROID_JAR:$ROOT/libs/zxing-core-3.5.3.jar" -d "$BUILD/classes" \
  @"$BUILD/sources.txt"

echo "=== 4. d8 生成 dex ==="
CLASS_FILES=$(find "$BUILD/classes" -name '*.class')
$BT/d8 --min-api 24 --lib "$ANDROID_JAR" --output "$BUILD/dex" \
  "$ROOT/libs/zxing-core-3.5.3.jar" $CLASS_FILES

echo "=== 5. 合并 dex ==="
cp "$BUILD/base.apk" "$BUILD/unsigned.apk"
( cd "$BUILD/dex" && zip -u -j "$BUILD/unsigned.apk" classes.dex >/dev/null )

echo "=== 6. zipalign ==="
$BT/zipalign -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

echo "=== 7. 签名 ==="
if [ ! -f "$ROOT/debug.keystore" ]; then
  keytool -genkeypair -v -keystore "$ROOT/debug.keystore" \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass android -keypass android \
    -dname "CN=Android Debug,O=Android,C=US"
fi
rm -f "$ROOT/Wave-Wifi-1.1-beta1-android.apk"
$BT/apksigner sign \
  --ks "$ROOT/debug.keystore" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$ROOT/Wave-Wifi-1.1-beta1-android.apk" \
  "$BUILD/aligned.apk"

echo "=== 完成 ==="
ls -lh "$ROOT/Wave-Wifi-1.1-beta1-android.apk"
$BT/apksigner verify "$ROOT/Wave-Wifi-1.1-beta1-android.apk" && echo "签名校验 OK"
