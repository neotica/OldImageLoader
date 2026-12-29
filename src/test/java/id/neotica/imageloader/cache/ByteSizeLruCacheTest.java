package id.neotica.imageloader.cache;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ByteSizeLruCacheTest {

    @Test
    public void putAndGetWithinBudget() {
        ByteSizeLruCache<String> cache = new ByteSizeLruCache<String>(100);
        cache.put("a", "A", 40);
        cache.put("b", "B", 50);
        assertEquals(90, cache.size());
        assertEquals("A", cache.get("a"));
        assertEquals("B", cache.get("b"));
    }

    @Test
    public void evictsLeastRecentlyUsedWhenOverBudget() {
        ByteSizeLruCache<String> cache = new ByteSizeLruCache<String>(100);
        cache.put("a", "A", 40);
        cache.put("b", "B", 40);
        cache.get("a");
        cache.put("c", "C", 40);
        assertEquals(80, cache.size());
        assertEquals("A", cache.get("a"));
        assertEquals("C", cache.get("c"));
        assertNull(cache.get("b"));
    }

    @Test
    public void replacingKeyAdjustsSize() {
        ByteSizeLruCache<String> cache = new ByteSizeLruCache<String>(100);
        cache.put("a", "A", 60);
        cache.put("a", "A2", 20);
        assertEquals(20, cache.size());
        assertEquals("A2", cache.get("a"));
    }

    @Test
    public void entryLargerThanBudgetIsNotStored() {
        ByteSizeLruCache<String> cache = new ByteSizeLruCache<String>(100);
        cache.put("big", "BIG", 101);
        assertEquals(0, cache.size());
        assertNull(cache.get("big"));
    }

    @Test
    public void removeAndClear() {
        ByteSizeLruCache<String> cache = new ByteSizeLruCache<String>(100);
        cache.put("a", "A", 10);
        cache.put("b", "B", 20);
        assertEquals("A", cache.remove("a"));
        assertEquals(20, cache.size());
        cache.clear();
        assertEquals(0, cache.size());
        assertEquals(0, cache.count());
    }
}
