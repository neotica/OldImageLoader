# OldImageLoader (OIL)

A small image loader for legacy Android — **minSdkVersion 3 (Android 1.5 Cupcake)** —
with real **WebP** decoding on every supported API level.

- Fetches over `HttpURLConnection` (`AsyncTask`/Retrofit/OkHttp-free).
- In-memory LRU cache with a byte budget, disk cache with SHA-1 keys and size cap.
- Fixed background thread pool, per-`ImageView` cancellation, recycled-row guard
  via the view tag, callbacks on the main thread.
- Placeholders for loading/empty/failure (same style as the Universal Image
  Loader API it replaces).
- **WebP:**
  - API < 14 (Cupcake–Gingerbread): decoded by bundled **libwebp** via JNI.
  - API 14–17: `BitmapFactory` first (lossy WebP), libwebp fallback (lossless/alpha).
  - API 18+: `BitmapFactory` first (full WebP), libwebp fallback.
  - Animated WebP: first frame only.
  - Non-WebP (PNG/JPEG/GIF): `BitmapFactory` with `inSampleSize` downscaling and
    target-size scaling.

Package: `id.neotica.imageloader`. Toolchain: Gradle 3.5, Android Gradle Plugin
2.3.2, compileSdk 25 / buildTools 25.0.0, Java 7 source (requires JDK 8 to run
the build).

## Usage

```java
// Application.onCreate()
ImageLoaderConfiguration config = new ImageLoaderConfiguration.Builder(this)
        .threadPoolSize(3)
        // optional overrides: .diskCacheDir(file), .memoryCacheSizeBytes(n),
        // .diskCacheSizeBytes(n), .stubImageRes(id), .emptyUriImageRes(id),
        // .failImageRes(id), .maxImageSize(new ImageSize(w, h)),
        // .connectTimeoutMs(n), .readTimeoutMs(n)
        .build();
ImageLoader.getInstance().init(this, config);

// In an adapter / activity
ImageLoader.getInstance().displayImage(url, imageView);
ImageLoader.getInstance().cancelDisplayTask(imageView);

// Screenshots with an explicit max size + callback
ImageLoader.getInstance().loadImage(url, new ImageSize(350, 350),
        new SimpleImageLoadingListener() {
            @Override
            public void onLoadingComplete(String uri, View view, Bitmap bitmap) {
                if (bitmap != null) imageView.setImageBitmap(bitmap);
            }
        });

// Cache clearing (disk cache lives under getCacheDir()/imageloader)
ImageLoader.getInstance().clearMemoryCache();
```

`displayImage` uses the `ImageView`'s single (unkeyed, API 3) tag to associate
requests with the view, so do not set your own tag on that `ImageView` while
using the loader.

## Building and testing

Requires JDK 8 and Android SDK platform 25 + build-tools 25.0.0.

```sh
./gradlew test            # unit tests
./gradlew assembleRelease # AAR with jni/armeabi/libwebp.so
```

The bundled native library (`src/main/jniLibs/armeabi/libwebp.so`) is prebuilt
and committed, so the NDK is not needed for normal builds. To rebuild it, see
`scripts/build-libwebp.sh` and `third_party/libwebp/README.md` (uses NDK r10e
for API 3 / armeabi).

API compatibility is guarded: the compiled classes are audited against
`api-versions.xml` for references newer than API 3, and native calls are wrapped
so a missing/incompatible `libwebp.so` degrades to `BitmapFactory`/failure
instead of crashing.

## Using it from HoloMarket (integration notes)

Not applied automatically — this library is standalone. To consume it:

1. Add as a git submodule:
   `git submodule add https://github.com/neotica/OldImageLoader.git libs/OldImageLoader`
2. In `settings.gradle`:
   `include ':OldImageLoader'` and
   `project(':OldImageLoader').projectDir = new File('libs/OldImageLoader')`
3. In `app/build.gradle`: remove UIL (`com.nostra13.universalimageloader:universal-image-loader:1.8.2`)
   and add `compile project(':OldImageLoader')`.
4. Replace the UIL call sites:
   - `NeostoreApp.onCreate()` → `ImageLoader.getInstance().init(this, config)` (defaults match the old placeholders/threads).
   - `AppAdapter`, `InfiniteAppsAdapter`, `DownloadsActivity`, `AppDetailActivity` →
     `ImageLoader.getInstance().displayImage(url, imageView)` and
     `cancelDisplayTask(imageView)`.
   - `AppDetailActivity` screenshot loading → `loadImage(url, new ImageSize(longSide, longSide), new SimpleImageLoadingListener() { ... })`.
   - `CacheCleaner` → `ImageLoader.getInstance().clearMemoryCache()` (disk cache is under `getCacheDir()/imageloader` and is cleared/sized by existing logic).
5. Update `THIRD_PARTY_NOTICES` (remove UIL, add libwebp BSD-3-Clause).

## License

GPL-3.0 (`LICENSE`). Third-party notices in `THIRD_PARTY_NOTICES`; libwebp is
BSD-3-Clause (`third_party/libwebp/COPYING`).
