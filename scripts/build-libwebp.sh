#!/bin/sh
# Rebuilds the bundled armeabi libwebp.so (libwebp 1.0.3 decoder + JNI glue).
#
# The library targets Android 1.5 (API 3) on armeabi/ARMv5TE, so it is built
# with the last NDK that supports API 3 and armeabi: r10e. The resulting
# stripped .so is committed at src/main/jniLibs/armeabi/libwebp.so and the
# Gradle build does not need the NDK at all.
#
# Usage:
#   scripts/build-libwebp.sh
#
# Optional overrides:
#   WORK_DIR=/path/to/work     scratch directory (default: /tmp/oldimageloader-build)
#   NDK_ZIP=/path/ndk.zip      reuse a downloaded NDK r10e archive
#   WEBP_TARBALL=/path.tar.gz  reuse a downloaded libwebp 1.0.3 tarball
#
# On Apple Silicon the NDK r10e x86_64 binaries must run under Rosetta; the
# script re-executes the toolchain helper with `arch -x86_64` automatically.

set -e

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
REPO_DIR=$(cd "$SCRIPT_DIR/.." && pwd)

NDK_URL="https://dl.google.com/android/repository/android-ndk-r10e-darwin-x86_64.zip"
NDK_SHA256="e205278fba12188c02037bfe3088eba34d8b5d96b1e71c8405f9e6e155a3bce4"
WEBP_VERSION="1.0.3"
WEBP_URL="https://storage.googleapis.com/downloads.webmproject.org/releases/webp/libwebp-${WEBP_VERSION}.tar.gz"
WEBP_SHA256="e20a07865c8697bba00aebccc6f54912d6bc333bb4d604e6b07491c1a226b34f"

WORK_DIR="${WORK_DIR:-/tmp/oldimageloader-build}"
NDK_ZIP="${NDK_ZIP:-$WORK_DIR/android-ndk-r10e-darwin-x86_64.zip}"
WEBP_TARBALL="${WEBP_TARBALL:-$WORK_DIR/libwebp-${WEBP_VERSION}.tar.gz}"
NDK_DIR="$WORK_DIR/android-ndk-r10e"
TOOLCHAIN_DIR="$WORK_DIR/android-3-arm-toolchain"
WEBP_SRC="$WORK_DIR/libwebp-${WEBP_VERSION}"
BUILD_DIR="$WORK_DIR/jni-build"

verify_sha256() {
    file="$1"
    expected="$2"
    if command -v shasum >/dev/null 2>&1; then
        actual=$(shasum -a 256 "$file" | awk '{print $1}')
    else
        actual=$(sha256sum "$file" | awk '{print $1}')
    fi
    if [ "$actual" != "$expected" ]; then
        echo "SHA-256 mismatch for $file" >&2
        echo "  expected $expected" >&2
        echo "  actual   $actual" >&2
        exit 1
    fi
}

mkdir -p "$WORK_DIR"

if [ ! -f "$NDK_ZIP" ]; then
    echo "Downloading NDK r10e..."
    curl -L --fail -o "$NDK_ZIP" "$NDK_URL"
fi
verify_sha256 "$NDK_ZIP" "$NDK_SHA256"

if [ ! -f "$WEBP_TARBALL" ]; then
    echo "Downloading libwebp ${WEBP_VERSION}..."
    curl -L --fail -o "$WEBP_TARBALL" "$WEBP_URL"
fi
verify_sha256 "$WEBP_TARBALL" "$WEBP_SHA256"

if [ ! -d "$NDK_DIR" ]; then
    echo "Extracting NDK r10e..."
    unzip -q "$NDK_ZIP" -d "$WORK_DIR"
fi

if [ ! -x "$TOOLCHAIN_DIR/bin/arm-linux-androideabi-gcc" ]; then
    echo "Creating android-3 ARM standalone toolchain..."
    MAKE_TC="$NDK_DIR/build/tools/make-standalone-toolchain.sh"
    TC_ARGS="--platform=android-3 --toolchain=arm-linux-androideabi-4.9 --arch=arm --install-dir=$TOOLCHAIN_DIR"
    if [ "$(uname -s)" = "Darwin" ] && [ "$(uname -m)" = "arm64" ]; then
        arch -x86_64 "$MAKE_TC" --system=darwin-x86_64 $TC_ARGS
    else
        "$MAKE_TC" $TC_ARGS
    fi
fi

if [ ! -d "$WEBP_SRC" ]; then
    echo "Extracting libwebp ${WEBP_VERSION}..."
    tar xzf "$WEBP_TARBALL" -C "$WORK_DIR"
fi

TC="$TOOLCHAIN_DIR/bin/arm-linux-androideabi"
CC="$TC-gcc"
AR="$TC-ar"
RANLIB="$TC-ranlib"
STRIP="$TC-strip"

echo "Building libwebpdecoder.a..."
cd "$WEBP_SRC"
CFLAGS="-Os -fPIC -march=armv5te -msoft-float -ffunction-sections -fdata-sections" \
LDFLAGS="-Wl,--gc-sections" \
./configure \
    --host=arm-linux-androideabi \
    --disable-shared \
    --enable-static \
    --enable-libwebpdecoder \
    --disable-libwebpmux \
    --disable-libwebpdemux \
    --disable-threading \
    --disable-neon \
    --disable-sse2 \
    --disable-sse4.1 \
    --disable-png \
    --disable-jpeg \
    --disable-tiff \
    --disable-gif \
    --disable-gl \
    --disable-sdl \
    CC="$CC" AR="$AR" RANLIB="$RANLIB" STRIP="$STRIP"
make -j4

echo "Building libwebp.so (JNI wrapper)..."
mkdir -p "$BUILD_DIR"
cd "$BUILD_DIR"
"$CC" -c -Os -fPIC -march=armv5te -msoft-float \
    -ffunction-sections -fdata-sections \
    -I"$WEBP_SRC/src" -I"$WEBP_SRC/src/webp" \
    "$REPO_DIR/src/main/jni/webp_android.c" -o webp_android.o
"$CC" -shared -Wl,--gc-sections -Wl,--no-undefined \
    -Wl,-soname,libwebp.so \
    -o libwebp.so webp_android.o \
    "$WEBP_SRC/src/.libs/libwebpdecoder.a" -lm
"$STRIP" --strip-unneeded libwebp.so

OUT="$REPO_DIR/src/main/jniLibs/armeabi/libwebp.so"
mkdir -p "$(dirname "$OUT")"
cp libwebp.so "$OUT"
echo "Wrote $OUT"
"$TC-readelf" -d "$OUT" | grep -E "NEEDED|SONAME"
