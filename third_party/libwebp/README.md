# libwebp (vendored prebuilt)

- **Upstream:** https://github.com/webmproject/libwebp
- **Version:** 1.0.3 (released 2018-07-12; the last 1.0.x before 1.1 changes)
- **Tarball:** https://storage.googleapis.com/downloads.webmproject.org/releases/webp/libwebp-1.0.3.tar.gz
- **SHA-256:** `e20a07865c8697bba00aebccc6f54912d6bc333bb4d604e6b07491c1a226b34f`
- **License:** BSD-3-Clause (see `COPYING`)
- **Bundled artifact:** `src/main/jniLibs/armeabi/libwebp.so` (decoder only, plus
  `src/main/jni/webp_android.c` JNI glue)

## How it was built

See `scripts/build-libwebp.sh`. In short:

1. NDK **r10e** (last NDK supporting `android-3` and `armeabi`), standalone
   toolchain `arm-linux-androideabi-4.9 --platform=android-3`.
2. libwebp configured `--disable-shared --enable-static --enable-libwebpdecoder
   --disable-libwebpmux --disable-libwebpdemux --disable-threading
   --disable-neon --disable-sse2 --disable-sse4.1 --disable-png --disable-jpeg
   --disable-tiff --disable-gif --disable-gl --disable-sdl`, built with
   `-Os -fPIC -march=armv5te -msoft-float`.
3. JNI wrapper compiled with the same flags, linked against
   `libwebpdecoder.a` + `-lm`, stripped with `--strip-unneeded`.

Only `armeabi` (ARMv5TE) is shipped: it is the ABI needed for API < 14 devices.
On API 14+ WebP is decoded by `BitmapFactory` and libwebp is only a fallback
for formats `BitmapFactory` cannot decode on that API level, so the other ABIs
are not worth the APK size.

To upgrade libwebp later, update the version/URL/SHA-256 in
`scripts/build-libwebp.sh` and re-run it.
