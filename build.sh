#!/usr/bin/env bash
# 只用 aapt + javac + d8 手工打包，不依赖 Gradle
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
AJ="${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}"
DXJAR="${DXJAR:-$ROOT/../tools/r30/dx.jar}"
D8JAR="${D8JAR:-$ROOT/../tools/d8.jar}"
B="$ROOT/build"
OUT="${OUT_APK:-$ROOT/每日打卡.apk}"

[ -f "$AJ" ] || { echo "缺少 android.jar: $AJ"; exit 1; }

rm -rf "$B"
mkdir -p "$B/gen" "$B/classes" "$B/dex"

echo "== 1/6 生成 R.java"
aapt package -f -m -J "$B/gen" -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" -A "$ROOT/assets" -I "$AJ"

echo "== 2/6 编译 Java"
find "$ROOT/src" "$B/gen" -name '*.java' > "$B/sources.txt"
javac -nowarn -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$AJ" -d "$B/classes" "@$B/sources.txt" 2>&1 | grep -v 'bootstrap class path\|已过时\|obsolete' || true
[ -f "$B/classes/com/dsh/monthcard/MainActivity.class" ] || { echo "编译失败"; exit 1; }

echo "== 3/6 转成 dex"
if [ -f "$DXJAR" ]; then
    java -cp "$DXJAR" com.android.dx.command.Main --dex --output="$B/classes.dex" "$B/classes"
else
    [ -f "$D8JAR" ] || { echo "缺少 dx.jar / d8.jar"; exit 1; }
    java -cp "$D8JAR" com.android.tools.r8.D8 --min-api 23 --lib "$AJ" \
        --output "$B/dex" $(find "$B/classes" -name '*.class')
    cp "$B/dex/classes.dex" "$B/classes.dex"
fi
[ -f "$B/classes.dex" ] || { echo "dex 生成失败"; exit 1; }

echo "== 4/6 打包资源"
aapt package -f -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" -A "$ROOT/assets" -I "$AJ" -F "$B/unsigned.apk"
( cd "$B" && zip -q -X "$B/unsigned.apk" classes.dex )

echo "== 5/6 对齐"
zipalign -f 4 "$B/unsigned.apk" "$B/aligned.apk"

echo "== 6/6 签名"
KS="$ROOT/debug.keystore"
if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
        -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" \
        -keyalg RSA -keysize 2048 -validity 10000 >/dev/null 2>&1
fi
rm -f "$OUT"
apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out "$OUT" "$B/aligned.apk"
apksigner verify --print-certs "$OUT" | head -3
echo "== 完成: $OUT  ($(du -h "$OUT" | cut -f1))"
