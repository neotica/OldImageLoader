package id.neotica.imageloader.cache;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Access-ordered LRU cache with a byte budget. Safe to use on API 3 (no
 * android.util.LruCache, which is API 12).
 */
public class ByteSizeLruCache<T> {

    private static final class Entry<T> {
        final T value;
        final long bytes;

        Entry(T value, long bytes) {
            this.value = value;
            this.bytes = bytes;
        }
    }

    private final LinkedHashMap<String, Entry<T>> map;
    private final long maxBytes;
    private long size;

    public ByteSizeLruCache(long maxBytes) {
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be positive");
        }
        this.maxBytes = maxBytes;
        this.map = new LinkedHashMap<String, Entry<T>>(16, 0.75f, true);
    }

    public synchronized T get(String key) {
        if (key == null) {
            return null;
        }
        Entry<T> entry = map.get(key);
        return entry == null ? null : entry.value;
    }

    public synchronized void put(String key, T value, long byteCount) {
        if (key == null || value == null) {
            return;
        }
        if (byteCount < 0) {
            byteCount = 0;
        }
        Entry<T> previous = map.remove(key);
        if (previous != null) {
            size -= previous.bytes;
        }
        if (byteCount > maxBytes) {
            return;
        }
        map.put(key, new Entry<T>(value, byteCount));
        size += byteCount;
        trimToSize();
    }

    public synchronized T remove(String key) {
        if (key == null) {
            return null;
        }
        Entry<T> removed = map.remove(key);
        if (removed == null) {
            return null;
        }
        size -= removed.bytes;
        return removed.value;
    }

    public synchronized void clear() {
        map.clear();
        size = 0;
    }

    public synchronized long size() {
        return size;
    }

    public synchronized int count() {
        return map.size();
    }

    public long maxBytes() {
        return maxBytes;
    }

    private void trimToSize() {
        if (size <= maxBytes) {
            return;
        }
        Iterator<Map.Entry<String, Entry<T>>> iterator = map.entrySet().iterator();
        while (size > maxBytes && iterator.hasNext()) {
            Map.Entry<String, Entry<T>> entry = iterator.next();
            size -= entry.getValue().bytes;
            iterator.remove();
        }
    }
}
