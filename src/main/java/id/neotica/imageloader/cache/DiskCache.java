package id.neotica.imageloader.cache;

import java.io.File;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import id.neotica.imageloader.network.CancelCheck;
import id.neotica.imageloader.network.Downloader;

public final class DiskCache {

    private static final String TMP_SUFFIX = ".tmp";

    private final File dir;
    private final long maxBytes;
    private final Object counterLock = new Object();
    private long tempCounter;

    public DiskCache(File dir, long maxBytes) {
        if (dir == null) {
            throw new IllegalArgumentException("dir must not be null");
        }
        this.dir = dir;
        this.maxBytes = maxBytes;
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    public File getDir() {
        return dir;
    }

    public File getFile(String uri) {
        File file = new File(dir, keyFor(uri));
        if (!file.isFile() || file.length() <= 0) {
            return null;
        }
        file.setLastModified(System.currentTimeMillis());
        return file;
    }

    public boolean download(String uri, Downloader downloader, CancelCheck cancel) {
        if (uri == null || downloader == null) {
            return false;
        }
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File temp = createTempFile(uri);
        boolean ok = downloader.download(uri, temp, cancel);
        if (!ok) {
            temp.delete();
            return false;
        }
        return commit(temp, uri);
    }

    public boolean commit(File temp, String uri) {
        if (temp == null || !temp.isFile() || temp.length() <= 0) {
            if (temp != null) {
                temp.delete();
            }
            return false;
        }
        File target = new File(dir, keyFor(uri));
        if (target.exists()) {
            target.delete();
        }
        boolean renamed = temp.renameTo(target);
        if (!renamed) {
            temp.delete();
            return false;
        }
        target.setLastModified(System.currentTimeMillis());
        trim();
        return true;
    }

    public void remove(String uri) {
        if (uri == null) {
            return;
        }
        File file = new File(dir, keyFor(uri));
        if (file.exists()) {
            file.delete();
        }
    }

    public void clear() {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (int i = 0; i < files.length; i++) {
            if (files[i].isDirectory()) {
                deleteRecursively(files[i]);
            } else {
                files[i].delete();
            }
        }
    }

    public long size() {
        File[] files = dir.listFiles();
        if (files == null) {
            return 0;
        }
        long total = 0;
        for (int i = 0; i < files.length; i++) {
            if (files[i].isFile() && !files[i].getName().endsWith(TMP_SUFFIX)) {
                total += files[i].length();
            }
        }
        return total;
    }

    public void trim() {
        if (maxBytes <= 0) {
            return;
        }
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        List<File> entries = new ArrayList<File>();
        long total = 0;
        for (int i = 0; i < files.length; i++) {
            File file = files[i];
            if (!file.isFile() || file.getName().endsWith(TMP_SUFFIX)) {
                continue;
            }
            entries.add(file);
            total += file.length();
        }
        if (total <= maxBytes) {
            return;
        }
        Collections.sort(entries, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                long diff = a.lastModified() - b.lastModified();
                if (diff < 0) {
                    return -1;
                }
                if (diff > 0) {
                    return 1;
                }
                return a.getName().compareTo(b.getName());
            }
        });
        for (int i = 0; i < entries.size() && total > maxBytes; i++) {
            File file = entries.get(i);
            long length = file.length();
            if (file.delete()) {
                total -= length;
            }
        }
    }

    private File createTempFile(String uri) {
        String name;
        synchronized (counterLock) {
            tempCounter++;
            name = keyFor(uri) + "." + System.currentTimeMillis() + "." + tempCounter + TMP_SUFFIX;
        }
        return new File(dir, name);
    }

    public static String keyFor(String uri) {
        if (uri == null) {
            uri = "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(uri.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (int i = 0; i < bytes.length; i++) {
                int value = bytes[i] & 0xFF;
                if (value < 16) {
                    sb.append('0');
                }
                sb.append(Integer.toHexString(value));
            }
            return sb.toString();
        } catch (Exception ignored) {
            return Integer.toHexString(uri.hashCode());
        }
    }

    private static void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (int i = 0; i < children.length; i++) {
                    deleteRecursively(children[i]);
                }
            }
        }
        file.delete();
    }
}
