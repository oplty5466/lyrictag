#!/bin/bash
set -e
cd "$(dirname "$0")"
WORK=$(pwd)
TOOLS=${TOOLS:-$WORK/../tools}
JDK=$(ls -d $TOOLS/jdk-17* | head -1)
BT=$TOOLS/android-15
AJAR=$TOOLS/android-35/android.jar
OUT=${1:-dist}
KEYSTORE=${KEYSTORE:-keystore/glass.keystore}
KEY_ALIAS=${KEY_ALIAS:-glass}
KS_PASS=${KS_PASS:-}
KEY_PASS=${KEY_PASS:-$KS_PASS}
if [ -z "$KS_PASS" ]; then echo "缺少签名密码：请设置 KS_PASS / KEY_PASS"; exit 1; fi

rm -rf build/classes build/dex
mkdir -p build/classes build/dex "$OUT"

echo "[1/6] javac"
find src -name "*.java" > build/sources.txt
$JDK/bin/javac -source 8 -target 8 -encoding UTF-8 -nowarn -classpath "$AJAR" -d build/classes @build/sources.txt

echo "[2/6] jar + d8"
cd build/classes && $JDK/bin/jar cf ../classes.jar . && cd "$WORK"
$BT/d8 --lib "$AJAR" --min-api 21 --output build/dex build/classes.jar

echo "[3/6] apktool resources"
$JDK/bin/java -jar $TOOLS/apktool.jar b res_apk -o build/res.apk >/dev/null

echo "[4/6] package"
rm -f build/unsigned.apk
cp build/res.apk build/unsigned.apk
cd build && zip -q -j unsigned.apk dex/classes.dex && cd "$WORK"

echo "[5/6] zipalign"
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk

echo "[6/6] sign"
$JDK/bin/java -jar $BT/lib/apksigner.jar sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KS_PASS --key-pass env:KEY_PASS --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$OUT/歌词标签_6.2.15Beta.apk" build/aligned.apk
echo "done -> $OUT/歌词标签_6.2.15Beta.apk"
