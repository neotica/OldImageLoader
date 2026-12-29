package id.neotica.imageloader.cache;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import id.neotica.imageloader.network.CancelCheck;
import id.neotica.imageloader.network.Downloader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DiskCacheTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void keyForIsDeterministicSha1() {
        String key = DiskCache.keyFor("http://example.com/a.png");
        assertEquals(40, key.length());
        assertEquals(key, DiskCache.keyFor("http://example.com/a.png"));
        assertFalse(key.equals(DiskCache.keyFor("http://example.com/b.png")));
    }

    @Test
    public void keyForKnownValue() {
        // sha1("abc") = a9993e364706816aba3e25717850c26c9cd0d89d
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", DiskCache.keyFor("abc"));
    }

    @Test
    public void downloadStoresFileAndGetFileReturnsIt() throws IOException {
        File dir = folder.newFolder("cache");
        DiskCache cache = new DiskCache(dir, 1024);
        String uri = "http://example.com/icon.png";
        Downloader downloader = new Downloader() {
            @Override
            public boolean download(String url, File destination, CancelCheck cancel) {
                try {
                    write(destination, new byte[]{1, 2, 3, 4});
                    return true;
                } catch (IOException e) {
                    return false;
                }
            }
        };
        assertTrue(cache.download(uri, downloader, null));
        File file = cache.getFile(uri);
        assertNotNull(file);
        assertEquals(4, file.length());
    }

    @Test
    public void failedDownloadLeavesNoCacheEntry() throws IOException {
        File dir = folder.newFolder("cache");
        DiskCache cache = new DiskCache(dir, 1024);
        String uri = "http://example.com/missing.png";
        Downloader downloader = new Downloader() {
            @Override
            public boolean download(String url, File destination, CancelCheck cancel) {
                try {
                    write(destination, new byte[]{1, 2, 3});
                } catch (IOException e) {
                    return false;
                }
                return false;
            }
        };
        assertFalse(cache.download(uri, downloader, null));
        assertNull(cache.getFile(uri));
        assertEquals(0, cache.size());
    }

    @Test
    public void trimEvictsOldestFilesWhenOverBudget() throws IOException {
        File dir = folder.newFolder("cache");
        DiskCache cache = new DiskCache(dir, 10);

        File first = new File(dir, DiskCache.keyFor("one"));
        write(first, new byte[6]);
        first.setLastModified(1000L);
        File second = new File(dir, DiskCache.keyFor("two"));
        write(second, new byte[6]);
        second.setLastModified(2000L);

        cache.trim();

        assertFalse(first.exists());
        assertTrue(second.exists());
        assertEquals(6, cache.size());
    }

    @Test
    public void removeAndClearDeleteFiles() throws IOException {
        File dir = folder.newFolder("cache");
        DiskCache cache = new DiskCache(dir, 1024);
        File a = new File(dir, DiskCache.keyFor("a"));
        File b = new File(dir, DiskCache.keyFor("b"));
        write(a, new byte[]{1});
        write(b, new byte[]{1});
        assertEquals(2, cache.size());

        cache.remove("a");
        assertFalse(a.exists());
        assertTrue(b.exists());

        cache.clear();
        assertFalse(b.exists());
        assertEquals(0, cache.size());
    }

    private static void write(File file, byte[] bytes) throws IOException {
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(bytes);
        } finally {
            out.close();
        }
    }
}
