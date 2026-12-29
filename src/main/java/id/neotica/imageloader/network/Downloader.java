package id.neotica.imageloader.network;

import java.io.File;

public interface Downloader {
    boolean download(String url, File destination, CancelCheck cancel);
}
