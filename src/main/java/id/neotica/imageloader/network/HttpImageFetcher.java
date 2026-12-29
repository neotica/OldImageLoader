package id.neotica.imageloader.network;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public final class HttpImageFetcher implements Downloader {

    private static final int BUFFER_SIZE = 8192;
    private static final long MAX_DOWNLOAD_BYTES = 50L * 1024L * 1024L;

    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    public HttpImageFetcher(int connectTimeoutMs, int readTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
    }

    @Override
    public boolean download(String url, File destination, CancelCheck cancel) {
        HttpURLConnection connection = null;
        InputStream in = null;
        FileOutputStream out = null;
        try {
            URL target = new URL(url);
            connection = (HttpURLConnection) target.openConnection();
            connection.setConnectTimeout(connectTimeoutMs);
            connection.setReadTimeout(readTimeoutMs);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept", "image/webp,image/*,*/*;q=0.8");
            connection.setRequestProperty("User-Agent", "OldImageLoader/1.0");

            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                return false;
            }

            in = connection.getInputStream();
            out = new FileOutputStream(destination);
            byte[] buffer = new byte[BUFFER_SIZE];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (cancel != null && cancel.isCancelled()) {
                    return false;
                }
                total += read;
                if (total > MAX_DOWNLOAD_BYTES) {
                    return false;
                }
                out.write(buffer, 0, read);
            }
            out.flush();
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            closeQuietly(out);
            closeQuietly(in);
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void closeQuietly(OutputStream out) {
        if (out == null) {
            return;
        }
        try {
            out.close();
        } catch (Throwable ignored) {
        }
    }

    private static void closeQuietly(InputStream in) {
        if (in == null) {
            return;
        }
        try {
            in.close();
        } catch (Throwable ignored) {
        }
    }
}
