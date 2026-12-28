#!/bin/bash
set -e
cd "$(dirname "$0")"
WORK=$(pwd)

if [ -n "$GITHUB_ACTIONS" ]; then
  ANDROID_HOME=${ANDROID_HOME:-$ANDROID_SDK_ROOT}
  JDK=${JAVA_HOME:?缺少 JAVA_HOME}
  BT=${BUILD_TOOLS:-$(ls -d "$ANDROID_HOME"/build-tools/* 2>/dev/null | sort -V | tail -1)}
  AJAR=${ANDROID_JAR:-$(ls "$ANDROID_HOME"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1)}
else
  TOOLS=${TOOLS:-$WORK/../tools}
  JDK=${JAVA_HOME:-$(ls -d $TOOLS/jdk-17* 2>/dev/null | head -1)}
  BT=${BUILD_TOOLS:-$TOOLS/android-15}
  AJAR=${ANDROID_JAR:-$TOOLS/android-35/android.jar}
fi
APKTOOL_JAR=${APKTOOL_JAR:-$TOOLS/apktool.jar}
OUT=${1:-dist}
KEYSTORE=${KEYSTORE:-keystore/glass.keystore}
KEY_ALIAS=${KEY_ALIAS:-glass}
KS_PASS=${KS_PASS:-}
KEY_PASS=${KEY_PASS:-$KS_PASS}

if [ -z "$JDK" ] || [ ! -x "$JDK/bin/javac" ]; then echo "缺少 JDK 17：请设置 JAVA_HOME 或 TOOLS"; exit 1; fi
if [ ! -x "$BT/d8" ] || [ ! -x "$BT/zipalign" ] || [ ! -f "$BT/lib/apksigner.jar" ]; then echo "缺少 Android build-tools：请检查 BUILD_TOOLS / TOOLS"; exit 1; fi
if [ ! -f "$AJAR" ]; then echo "缺少 android.jar：请检查 ANDROID_JAR / TOOLS"; exit 1; fi
if [ ! -f "$APKTOOL_JAR" ]; then echo "缺少 apktool.jar：请设置 APKTOOL_JAR 或放入 TOOLS 目录"; exit 1; fi
if [ -z "$KS_PASS" ]; then echo "缺少签名密码：请设置 KS_PASS / KEY_PASS"; exit 1; fi
if [ ! -f "$KEYSTORE" ]; then echo "找不到签名文件：$KEYSTORE"; exit 1; fi

VERSION_NAME=$(awk '/versionName:/{print $2; exit}' res_apk/apktool.yml | tr -d '"\r')
if [ -z "$VERSION_NAME" ]; then echo "无法从 res_apk/apktool.yml 读取 versionName"; exit 1; fi
OUT_APK=${OUT_APK:-$OUT/歌词标签_${VERSION_NAME}.apk}

rm -rf build/classes build/dex
mkdir -p build/classes build/dex "$OUT"

echo "[1/6] javac"
find src -name "*.java" > build/sources.txt
"$JDK/bin/javac" -source 8 -target 8 -encoding UTF-8 -nowarn -classpath "$AJAR" -d build/classes @build/sources.txt

echo "[2/6] jar + d8"
cd build/classes && "$JDK/bin/jar" cf ../classes.jar . && cd "$WORK"
"$BT/d8" --lib "$AJAR" --min-api 21 --output build/dex build/classes.jar

echo "[3/6] apktool resources"
"$JDK/bin/java" -jar "$APKTOOL_JAR" b res_apk -o build/res.apk >/dev/null

echo "[4/6] package"
rm -f build/unsigned.apk
cp build/res.apk build/unsigned.apk
cd build && zip -q -j unsigned.apk dex/classes.dex && cd "$WORK"

echo "[5/6] zipalign"
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

echo "[6/6] sign"
"$JDK/bin/java" -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KS_PASS --key-pass env:KEY_PASS --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$OUT_APK" build/aligned.apk
echo "done -> $OUT_APK"