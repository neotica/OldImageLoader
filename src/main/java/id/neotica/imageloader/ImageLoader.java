package id.neotica.imageloader;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.io.File;

import id.neotica.imageloader.cache.DiskCache;
import id.neotica.imageloader.cache.MemoryBitmapCache;
import id.neotica.imageloader.decode.BitmapDecoder;
import id.neotica.imageloader.network.Downloader;
import id.neotica.imageloader.network.HttpImageFetcher;

/**
 * Minimal image loader for legacy Android (API 3+). Decodes WebP through
 * libwebp on API < 14 and through BitmapFactory (with a libwebp fallback) on
 * newer APIs.
 *
 * <p>ImageView usage owns the view's single unkeyed tag (API 3 has no keyed
 * tags); callers should not reuse ImageView tags themselves while using
 * displayImage.
 */
public final class ImageLoader {

    private static final ImageLoader INSTANCE = new ImageLoader();

    public static ImageLoader getInstance() {
        return INSTANCE;
    }

    private final Object initLock = new Object();
    private volatile boolean initialized;

    private ImageLoaderConfiguration configuration;
    private MemoryBitmapCache memoryCache;
    private DiskCache diskCache;
    private RequestQueue requestQueue;
    private Handler mainHandler;
    private Downloader downloader;
    private BitmapDecoder decoder;

    private ImageLoader() {
    }

    public void init(Context context, ImageLoaderConfiguration configuration) {
        if (context == null) {
            throw new IllegalArgumentException("context must not be null");
        }
        if (configuration == null) {
            throw new IllegalArgumentException("configuration must not be null");
        }
        synchronized (initLock) {
            if (initialized) {
                return;
            }
            this.configuration = configuration;
            this.diskCache = new DiskCache(configuration.getDiskCacheDir(), configuration.getDiskCacheSizeBytes());
            this.memoryCache = new MemoryBitmapCache(configuration.getMemoryCacheSizeBytes());
            this.downloader = new HttpImageFetcher(configuration.getConnectTimeoutMs(), configuration.getReadTimeoutMs());
            this.decoder = new BitmapDecoder();
            this.mainHandler = new Handler(Looper.getMainLooper());
            this.requestQueue = new RequestQueue(configuration.getThreadPoolSize(), new Pipeline());
            this.initialized = true;
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void displayImage(String uri, ImageView imageView) {
        displayImage(uri, imageView, null, null);
    }

    public void displayImage(String uri, ImageView imageView, ImageLoadingListener listener) {
        displayImage(uri, imageView, null, listener);
    }

    public void displayImage(String uri, ImageView imageView, ImageSize targetSize,
                             ImageLoadingListener listener) {
        ensureInitialized();
        if (imageView == null) {
            return;
        }
        requestQueue.cancelForView(imageView);
        if (uri == null || uri.length() == 0) {
            imageView.setTag(null);
            if (configuration.getEmptyUriImageRes() != 0) {
                imageView.setImageResource(configuration.getEmptyUriImageRes());
            }
            if (listener != null) {
                listener.onLoadingFailed(uri, imageView, "empty_uri");
            }
            return;
        }

        imageView.setTag(uri);
        ImageSize size = targetSize != null ? targetSize : sizeForView(imageView);
        String cacheKey = MemoryBitmapCache.key(uri, size);
        Bitmap cached = memoryCache.get(cacheKey);
        if (listener != null) {
            listener.onLoadingStarted(uri, imageView);
        }
        if (cached != null) {
            imageView.setImageBitmap(cached);
            if (listener != null) {
                listener.onLoadingComplete(uri, imageView, cached);
            }
            return;
        }

        if (configuration.getStubImageRes() != 0) {
            imageView.setImageResource(configuration.getStubImageRes());
        }
        requestQueue.submit(new ImageRequest(uri, size, imageView, listener));
    }

    public void loadImage(String uri, ImageSize targetSize, ImageLoadingListener listener) {
        ensureInitialized();
        if (listener == null) {
            return;
        }
        if (uri == null || uri.length() == 0) {
            listener.onLoadingStarted(uri, null);
            listener.onLoadingFailed(uri, null, "empty_uri");
            return;
        }
        ImageSize size = targetSize != null ? targetSize : configuration.getMaxImageSize();
        String cacheKey = MemoryBitmapCache.key(uri, size);
        Bitmap cached = memoryCache.get(cacheKey);
        listener.onLoadingStarted(uri, null);
        if (cached != null) {
            postComplete(new ImageRequest(uri, size, null, listener), cached);
            return;
        }
        requestQueue.submit(new ImageRequest(uri, size, null, listener));
    }

    public void cancelDisplayTask(ImageView imageView) {
        if (imageView == null) {
            return;
        }
        imageView.setTag(null);
        if (requestQueue != null) {
            requestQueue.cancelForView(imageView);
        }
    }

    public void clearMemoryCache() {
        if (memoryCache != null) {
            memoryCache.clear();
        }
    }

    public void clearDiskCache() {
        if (diskCache != null) {
            diskCache.clear();
        }
    }

    public void onLowMemory() {
        clearMemoryCache();
    }

    private void ensureInitialized() {
        if (!initialized) {
            throw new IllegalStateException("ImageLoader.init() must be called first");
        }
    }

    private ImageSize sizeForView(ImageView view) {
        int width = view.getWidth();
        int height = view.getHeight();
        if (width > 0 && height > 0) {
            return new ImageSize(width, height);
        }
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.width > 0 && params.height > 0) {
            return new ImageSize(params.width, params.height);
        }
        return configuration.getMaxImageSize();
    }

    private void postComplete(final ImageRequest request, final Bitmap bitmap) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (request.isCancelled()) {
                    notifyCancelled(request);
                    return;
                }
                ImageView view = request.getView();
                if (view != null) {
                    Object tag = view.getTag();
                    if (!(request.getUri().equals(tag))) {
                        return;
                    }
                    view.setImageBitmap(bitmap);
                }
                ImageLoadingListener listener = request.getListener();
                if (listener != null) {
                    listener.onLoadingComplete(request.getUri(), view, bitmap);
                }
            }
        });
    }

    private void postFailed(final ImageRequest request, final String reason) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (request.isCancelled()) {
                    notifyCancelled(request);
                    return;
                }
                ImageView view = request.getView();
                if (view != null) {
                    Object tag = view.getTag();
                    if (!(request.getUri().equals(tag))) {
                        return;
                    }
                    if (configuration.getFailImageRes() != 0) {
                        view.setImageResource(configuration.getFailImageRes());
                    }
                }
                ImageLoadingListener listener = request.getListener();
                if (listener != null) {
                    listener.onLoadingFailed(request.getUri(), view, reason);
                }
            }
        });
    }

    private void postCancelled(final ImageRequest request) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                notifyCancelled(request);
            }
        });
    }

    private void notifyCancelled(ImageRequest request) {
        ImageLoadingListener listener = request.getListener();
        if (listener != null) {
            listener.onLoadingCancelled(request.getUri(), request.getView());
        }
    }

    private final class Pipeline implements RequestQueue.Processor {

        @Override
        public void process(ImageRequest request) {
            if (request.isCancelled()) {
                postCancelled(request);
                return;
            }
            String uri = request.getUri();
            ImageSize targetSize = request.getTargetSize();
            String memoryKey = MemoryBitmapCache.key(uri, targetSize);

            Bitmap cached = memoryCache.get(memoryKey);
            if (cached != null) {
                postComplete(request, cached);
                return;
            }

            File file = diskCache.getFile(uri);
            if (file == null) {
                boolean downloaded = diskCache.download(uri, downloader, request);
                if (request.isCancelled()) {
                    postCancelled(request);
                    return;
                }
                if (!downloaded) {
                    postFailed(request, "download_failed");
                    return;
                }
                file = diskCache.getFile(uri);
            }
            if (file == null) {
                postFailed(request, "cache_miss");
                return;
            }
            if (request.isCancelled()) {
                postCancelled(request);
                return;
            }

            Bitmap bitmap = decoder.decode(file, targetSize);
            if (bitmap == null) {
                diskCache.remove(uri);
                postFailed(request, "decode_failed");
                return;
            }
            if (request.isCancelled()) {
                postCancelled(request);
                return;
            }
            memoryCache.put(memoryKey, bitmap);
            postComplete(request, bitmap);
        }
    }
}
