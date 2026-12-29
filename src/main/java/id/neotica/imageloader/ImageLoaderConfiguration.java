package id.neotica.imageloader;

import android.content.Context;
import android.util.DisplayMetrics;

import java.io.File;

public final class ImageLoaderConfiguration {

    private final File diskCacheDir;
    private final long memoryCacheSizeBytes;
    private final long diskCacheSizeBytes;
    private final int threadPoolSize;
    private final int stubImageRes;
    private final int emptyUriImageRes;
    private final int failImageRes;
    private final ImageSize maxImageSize;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    private ImageLoaderConfiguration(Builder b) {
        this.diskCacheDir = b.diskCacheDir;
        this.memoryCacheSizeBytes = b.memoryCacheSizeBytes;
        this.diskCacheSizeBytes = b.diskCacheSizeBytes;
        this.threadPoolSize = b.threadPoolSize;
        this.stubImageRes = b.stubImageRes;
        this.emptyUriImageRes = b.emptyUriImageRes;
        this.failImageRes = b.failImageRes;
        this.maxImageSize = b.maxImageSize;
        this.connectTimeoutMs = b.connectTimeoutMs;
        this.readTimeoutMs = b.readTimeoutMs;
    }

    public File getDiskCacheDir() {
        return diskCacheDir;
    }

    public long getMemoryCacheSizeBytes() {
        return memoryCacheSizeBytes;
    }

    public long getDiskCacheSizeBytes() {
        return diskCacheSizeBytes;
    }

    public int getThreadPoolSize() {
        return threadPoolSize;
    }

    public int getStubImageRes() {
        return stubImageRes;
    }

    public int getEmptyUriImageRes() {
        return emptyUriImageRes;
    }

    public int getFailImageRes() {
        return failImageRes;
    }

    public ImageSize getMaxImageSize() {
        return maxImageSize;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public static final class Builder {

        private File diskCacheDir;
        private long memoryCacheSizeBytes;
        private long diskCacheSizeBytes = 32L * 1024L * 1024L;
        private int threadPoolSize = 3;
        private int stubImageRes = android.R.drawable.ic_menu_gallery;
        private int emptyUriImageRes = android.R.drawable.sym_def_app_icon;
        private int failImageRes = android.R.drawable.ic_delete;
        private ImageSize maxImageSize;
        private int connectTimeoutMs = 15000;
        private int readTimeoutMs = 20000;

        public Builder(Context context) {
            if (context == null) {
                throw new IllegalArgumentException("context must not be null");
            }
            File base = context.getCacheDir();
            if (base == null) {
                base = context.getFilesDir();
            }
            this.diskCacheDir = new File(base, "imageloader");
            this.memoryCacheSizeBytes = defaultMemoryCacheSize();
            this.maxImageSize = defaultMaxImageSize(context);
        }

        private static long defaultMemoryCacheSize() {
            long max = Runtime.getRuntime().maxMemory();
            if (max <= 0) {
                return 4L * 1024L * 1024L;
            }
            long size = max / 8;
            if (size < 1024L * 1024L) {
                size = 1024L * 1024L;
            }
            if (size > 16L * 1024L * 1024L) {
                size = 16L * 1024L * 1024L;
            }
            return size;
        }

        private static ImageSize defaultMaxImageSize(Context context) {
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            int w = metrics.widthPixels > 0 ? metrics.widthPixels : 480;
            int h = metrics.heightPixels > 0 ? metrics.heightPixels : 480;
            return new ImageSize(w, h);
        }

        public Builder diskCacheDir(File dir) {
            if (dir == null) {
                throw new IllegalArgumentException("diskCacheDir must not be null");
            }
            this.diskCacheDir = dir;
            return this;
        }

        public Builder memoryCacheSizeBytes(long bytes) {
            if (bytes <= 0) {
                throw new IllegalArgumentException("memoryCacheSizeBytes must be positive");
            }
            this.memoryCacheSizeBytes = bytes;
            return this;
        }

        public Builder diskCacheSizeBytes(long bytes) {
            if (bytes <= 0) {
                throw new IllegalArgumentException("diskCacheSizeBytes must be positive");
            }
            this.diskCacheSizeBytes = bytes;
            return this;
        }

        public Builder threadPoolSize(int size) {
            if (size <= 0) {
                throw new IllegalArgumentException("threadPoolSize must be positive");
            }
            this.threadPoolSize = size;
            return this;
        }

        public Builder stubImageRes(int resId) {
            this.stubImageRes = resId;
            return this;
        }

        public Builder emptyUriImageRes(int resId) {
            this.emptyUriImageRes = resId;
            return this;
        }

        public Builder failImageRes(int resId) {
            this.failImageRes = resId;
            return this;
        }

        public Builder maxImageSize(ImageSize size) {
            if (size == null) {
                throw new IllegalArgumentException("maxImageSize must not be null");
            }
            this.maxImageSize = size;
            return this;
        }

        public Builder connectTimeoutMs(int timeoutMs) {
            if (timeoutMs <= 0) {
                throw new IllegalArgumentException("connectTimeoutMs must be positive");
            }
            this.connectTimeoutMs = timeoutMs;
            return this;
        }

        public Builder readTimeoutMs(int timeoutMs) {
            if (timeoutMs <= 0) {
                throw new IllegalArgumentException("readTimeoutMs must be positive");
            }
            this.readTimeoutMs = timeoutMs;
            return this;
        }

        public ImageLoaderConfiguration build() {
            return new ImageLoaderConfiguration(this);
        }
    }
}
