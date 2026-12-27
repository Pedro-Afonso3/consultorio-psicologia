#!/bin/bash
set -e
export JAVA_HOME=$HOME/workspace/jdk17
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/workspace/android-sdk
BT=$SDK/build-tools/34.0.0
APP=$HOME/workspace/consultorio-app
cd $APP
PASS=$(cat keystore.pass)
rm -rf build && mkdir -p build/gen build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/app-unsigned.apk -I $SDK/platforms/android-34/android.jar \
  --manifest AndroidManifest.xml --java build/gen build/res.zip
$JAVA_HOME/bin/javac -encoding UTF-8 -source 8 -target 8 -cp $SDK/platforms/android-34/android.jar \
  -d build/classes $(find src build/gen -name "*.java") 2>/dev/null || \
$JAVA_HOME/bin/javac -encoding UTF-8 -cp $SDK/platforms/android-34/android.jar \
  -d build/classes $(find src build/gen -name "*.java")
cd build/classes && jar cf ../classes.jar . && cd $APP
$BT/d8 --min-api 24 --lib $SDK/platforms/android-34/android.jar --output build/dex build/classes.jar
cd build/dex && zip -q ../app-unsigned.apk classes.dex && cd $APP
$BT/zipalign -f 4 build/app-unsigned.apk build/app-aligned.apk
if [ ! -f consultorio.keystore ]; then
  $JAVA_HOME/bin/keytool -genkeypair -keystore consultorio.keystore -alias consultorio \
    -keyalg RSA -keysize 2048 -validity 10000 -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Pedro Consultorio" >/dev/null 2>&1
fi
mkdir -p $HOME/workspace/your_files
$BT/apksigner sign --ks consultorio.keystore --ks-pass pass:"$PASS" --key-pass pass:"$PASS" \
  --out $HOME/workspace/your_files/consultorio.apk build/app-aligned.apk
$BT/apksigner verify $HOME/workspace/your_files/consultorio.apk && echo ASSINATURA_OK
ls -la $HOME/workspace/your_files/consultorio.apk
