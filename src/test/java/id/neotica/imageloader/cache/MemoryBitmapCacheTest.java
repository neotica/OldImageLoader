package id.neotica.imageloader.cache;

import android.graphics.Bitmap;

import org.junit.Test;

import id.neotica.imageloader.ImageSize;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MemoryBitmapCacheTest {

    @Test
    public void keyIncludesUriAndSize() {
        ImageSize size = new ImageSize(100, 200);
        String key = MemoryBitmapCache.key("http://example.com/a.png", size);
        assertEquals("http://example.com/a.png@100x200", key);
    }

    @Test
    public void computesByteSizeFromRowBytesAndHeight() {
        Bitmap bitmap = mock(Bitmap.class);
        when(bitmap.getRowBytes()).thenReturn(400);
        when(bitmap.getHeight()).thenReturn(100);

        MemoryBitmapCache cache = new MemoryBitmapCache(100000);
        cache.put("key", bitmap);

        assertEquals(40000, cache.size());
        assertEquals(1, cache.count());
        assertEquals(bitmap, cache.get("key"));
        cache.clear();
        assertNull(cache.get("key"));
        assertEquals(0, cache.size());
    }

    @Test
    public void ignoresNullBitmap() {
        MemoryBitmapCache cache = new MemoryBitmapCache(1000);
        cache.put("key", null);
        assertEquals(0, cache.count());
    }
}
