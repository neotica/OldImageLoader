package id.neotica.imageloader.cache;

import android.graphics.Bitmap;

import id.neotica.imageloader.ImageSize;

public final class MemoryBitmapCache {

    private final ByteSizeLruCache<Bitmap> cache;

    public MemoryBitmapCache(long maxBytes) {
        this.cache = new ByteSizeLruCache<Bitmap>(maxBytes);
    }

    public Bitmap get(String key) {
        return cache.get(key);
    }

    public void put(String key, Bitmap bitmap) {
        if (bitmap == null) {
            return;
        }
        long bytes = (long) bitmap.getRowBytes() * (long) bitmap.getHeight();
        cache.put(key, bitmap, bytes);
    }

    public void remove(String key) {
        cache.remove(key);
    }

    public void clear() {
        cache.clear();
    }

    public long size() {
        return cache.size();
    }

    public int count() {
        return cache.count();
    }

    public static String key(String uri, ImageSize size) {
        return uri + "@" + size.getWidth() + "x" + size.getHeight();
    }
}
