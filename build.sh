#!/bin/bash
set -e
cd /workspace/JapaMala
BT=/tmp/bt/android-14
# build-tools and the platform are unpacked from the zips kept in /workspace/dl
if [ ! -x "$BT/aapt2" ]; then mkdir -p /tmp/bt && unzip -q -o /workspace/dl/bt34.zip -d /tmp/bt; fi
JAR=/workspace/sdk/platforms/android-34/android.jar
if [ ! -f "$JAR" ]; then mkdir -p /workspace/sdk/platforms && unzip -q -o /workspace/dl/plat34.zip -d /workspace/sdk/platforms; fi
JDK=/tmp/tc/tools/jdk-17.0.12+7
export JAVA_HOME=$JDK
export PATH=$JDK/bin:$PATH
KS=/workspace/TasbeehApp/keystore/tasbeeh-release.jks
# the keystore password never lives in this tree: it comes from the environment
if [ -z "${KS_PASS:-}" ]; then
  echo "BUILD STOPPED: set KS_PASS to the keystore password (it is kept outside the repo)"
  exit 1
fi
N=${N:-87}
OUT="/workspace/out/Japa Deepam $N.apk"

rm -rf build && mkdir -p build/gen build/classes build/dex build/aligned

echo "== duplicate check"
python3 tools/check-duplicates.py app/src/main/assets || { echo "BUILD STOPPED: a text is duplicated across sections"; exit 1; }

echo "== aapt2 compile"
$BT/aapt2 compile --dir app/src/main/res -o build/res.zip

echo "== aapt2 link"
$BT/aapt2 link -o build/base.apk \
  -I "$JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets \
  build/res.zip \
  --java build/gen \
  --min-sdk-version 29 --target-sdk-version 34 \
  --version-code $N --version-name $N

echo "== javac"
find app/src/main/java build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 --release 11 -classpath "$JAR" -d build/classes @build/sources.txt

echo "== d8"
find build/classes -name '*.class' > build/classlist.txt
$BT/d8 --lib "$JAR" --min-api 29 --release --output build/dex @build/classlist.txt

echo "== package"
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -X ../unsigned.apk classes.dex)

echo "== align + sign"
$BT/zipalign -p -f 4 build/unsigned.apk build/aligned.apk
mkdir -p /workspace/out
$BT/apksigner sign --ks "$KS" --ks-pass env:KS_PASS --key-pass env:KS_PASS \
  --ks-key-alias tasbeeh --out "$OUT" build/aligned.apk

echo "== result"
ls -la "$OUT"
$BT/aapt2 dump badging "$OUT" | head -12
