#!/bin/bash
set -euo pipefail
export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_SDK_ROOT:-$HOME/workspace/tools/android-sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
PROJ="$(cd "$(dirname "$0")" && pwd)"
PRIV="${PRIV:-$HOME/workspace/barcode-widget-private}"
[ -d "$PRIV" ] || PRIV="$PROJ/.private"
OUTDIR="${OUTDIR:-$HOME/workspace/your_files/barcode-widget}"
[ -d "$(dirname "$OUTDIR")" ] || OUTDIR="$PROJ/out"
BUILD="$PROJ/build"
rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/classes" "$BUILD/dex" "$OUTDIR" "$PRIV"
chmod 700 "$PRIV" || true
mkdir -p "$PROJ/libs"
if [ ! -f "$PROJ/libs/core-3.5.3.jar" ]; then
  curl -fL -o "$PROJ/libs/core-3.5.3.jar" \
    https://repo1.maven.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar
fi

"$BT/aapt2" compile --dir "$PROJ/res" -o "$BUILD/compiled/res.zip"
"$BT/aapt2" link -o "$BUILD/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$PROJ/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  "$BUILD/compiled/res.zip"

javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -cp "$PROJ/libs/core-3.5.3.jar" \
  -d "$BUILD/classes" \
  "$BUILD/gen/app/mm/barcodewidget/R.java" \
  "$PROJ/src/app/mm/barcodewidget/Barcodes.java" \
  "$PROJ/src/app/mm/barcodewidget/BarcodeWidgetProvider.java" \
  "$PROJ/src/app/mm/barcodewidget/CarrierWidgetProvider.java" \
  "$PROJ/src/app/mm/barcodewidget/MemberWidgetProvider.java" \
  "$PROJ/src/app/mm/barcodewidget/CopyActivity.java" \
  "$PROJ/src/app/mm/barcodewidget/MainActivity.java"

"$BT/d8" --lib "$ANDROID_JAR" --output "$BUILD/dex" \
  $(find "$BUILD/classes" -name "*.class") "$PROJ/libs/core-3.5.3.jar"

cp "$BUILD/base.apk" "$BUILD/unsigned.apk"
cd "$BUILD/dex" && zip -q "$BUILD/unsigned.apk" classes.dex

"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

KS="$PRIV/barcode-widget.keystore"
PWFILE="$PRIV/keystore-password.txt"
if [ ! -f "$KS" ]; then
  if [ ! -f "$PWFILE" ]; then
    python3 -c "import secrets,string;print(''.join(secrets.choice(string.ascii_letters+string.digits) for _ in range(32)))" > "$PWFILE"
    chmod 600 "$PWFILE"
  fi
  keytool -genkeypair -keystore "$KS" -alias barcode-widget \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass:file "$PWFILE" -keypass:file "$PWFILE" \
    -dname "CN=Barcode Widget, O=MM, C=TW" >/dev/null 2>&1
  chmod 600 "$KS"
fi

"$BT/apksigner" sign \
  --ks "$KS" --ks-key-alias barcode-widget \
  --ks-pass "file:$PWFILE" \
  --out "$BUILD/signed.apk" \
  "$BUILD/aligned.apk"
rm -f "$BUILD/signed.apk.idsig"
cp "$BUILD/signed.apk" "$OUTDIR/結帳條碼.apk"
echo "BUILT"
ls -lh "$OUTDIR"
sha256sum "$OUTDIR/結帳條碼.apk"
