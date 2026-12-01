#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="$ROOT/build/manual"
ANDROID_JAR="${ANDROID_JAR:-$HOME/toolchain/p34/android-34/android.jar}"
KEYSTORE="$ROOT/build/debug.keystore"
APK="$ROOT/build/TikTokLiteTv.apk"

PKG="com.tiktoklite.tv"
MIN_SDK=24
TARGET_SDK=34
VERSION_CODE=4
VERSION_NAME="1.3"

for tool in aapt2 javac d8 zipalign apksigner keytool zip unzip cargo rustc; do
    command -v "$tool" >/dev/null 2>&1 || { echo "missing tool: $tool"; exit 1; }
done
[ -f "$ANDROID_JAR" ] || { echo "android.jar not found"; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/apk" "$ROOT/build"

# --- compile Rust for all ABIs ---
cd "$ROOT"
for target in aarch64-linux-android armv7-linux-androideabi; do
    echo ">> building rust target $target"
    cargo build --release --target "$target"
done

# map target -> abi
declare -A ABI=(
  [aarch64-linux-android]=arm64-v8a
  [armv7-linux-androideabi]=armeabi-v7a
)
mkdir -p "$OUT/lib"
for target in aarch64-linux-android armv7-linux-androideabi; do
    abi="${ABI[$target]}"
    mkdir -p "$OUT/lib/$abi"
    cp "$ROOT/target/$target/release/libtiktoklite_tv.so" "$OUT/lib/$abi/"
done

# --- resources ---
echo ">> compiling resources"
aapt2 compile --dir "$ROOT/res" -o "$OUT/res.zip"

echo ">> linking resources"
aapt2 link \
    -o "$OUT/base.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$ROOT/AndroidManifest.xml" \
    -R "$OUT/res.zip" \
    --java "$OUT/gen" \
    --min-sdk-version "$MIN_SDK" \
    --target-sdk-version "$TARGET_SDK" \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME" \
    --auto-add-overlay

# --- javac ---
echo ">> compiling java"
find "$ROOT/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 \
    -bootclasspath "$ANDROID_JAR" \
    -classpath "$ANDROID_JAR" \
    -encoding UTF-8 -nowarn \
    -d "$OUT/classes" \
    @"$OUT/sources.txt"

# --- d8 ---
echo ">> dexing"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
d8 --lib "$ANDROID_JAR" --min-api "$MIN_SDK" --release \
    --output "$OUT/dex" $(cat "$OUT/classes.txt")

# --- package ---
echo ">> packaging"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
( cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes.dex )
for abi in arm64-v8a armeabi-v7a; do
    mkdir -p "$OUT/stage/lib/$abi"
    cp "$OUT/lib/$abi/libtiktoklite_tv.so" "$OUT/stage/lib/$abi/"
done
( cd "$OUT/stage" && zip -r -0 -q -X "$OUT/unsigned.apk" lib )

zipalign -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -alias fixtok -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass fixtok -keypass fixtok -dname "CN=TikTok Lite TV, O=Rust, C=VN" >/dev/null 2>&1
fi

apksigner sign --ks "$KEYSTORE" --ks-pass pass:fixtok --key-pass pass:fixtok --out "$APK" "$OUT/aligned.apk"
apksigner verify --print-certs "$APK" | head -n 4
echo "done: $APK"
ls -lh "$APK"
