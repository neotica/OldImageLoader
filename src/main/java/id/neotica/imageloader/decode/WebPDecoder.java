package id.neotica.imageloader.decode;

import android.graphics.Bitmap;

public final class WebPDecoder {

    private static final int MAX_DIMENSION = 8192;
    private static final long MAX_OUTPUT_PIXELS = 16L * 1024L * 1024L;
    private static final boolean LIBRARY_AVAILABLE;

    static {
        boolean loaded = false;
        try {
            System.loadLibrary("webp");
            loaded = true;
        } catch (Throwable ignored) {
            loaded = false;
        }
        LIBRARY_AVAILABLE = loaded;
    }

    private WebPDecoder() {
    }

    public static boolean isAvailable() {
        return LIBRARY_AVAILABLE;
    }

    public static Bitmap decodeScaled(byte[] data, int maxWidth, int maxHeight) {
        if (!LIBRARY_AVAILABLE || data == null || data.length == 0) {
            return null;
        }
        try {
            int[] info = nativeGetInfo(data);
            if (info == null || info.length < 2) {
                return null;
            }
            int srcWidth = info[0];
            int srcHeight = info[1];
            if (srcWidth <= 0 || srcHeight <= 0
                    || srcWidth > MAX_DIMENSION || srcHeight > MAX_DIMENSION) {
                return null;
            }

            int targetWidth = srcWidth;
            int targetHeight = srcHeight;
            if (maxWidth > 0 && maxHeight > 0) {
                float scale = Math.min((float) maxWidth / srcWidth, (float) maxHeight / srcHeight);
                if (scale < 1f) {
                    targetWidth = Math.max(1, Math.round(srcWidth * scale));
                    targetHeight = Math.max(1, Math.round(srcHeight * scale));
                }
            }
            if (targetWidth <= 0 || targetHeight <= 0
                    || targetWidth > MAX_DIMENSION || targetHeight > MAX_DIMENSION
                    || ((long) targetWidth * (long) targetHeight) > MAX_OUTPUT_PIXELS) {
                return null;
            }

            int[] pixels = nativeDecodeArgb(data, targetWidth, targetHeight);
            if (pixels == null || pixels.length != targetWidth * targetHeight) {
                return null;
            }
            return Bitmap.createBitmap(pixels, targetWidth, targetHeight, Bitmap.Config.ARGB_8888);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static native int[] nativeGetInfo(byte[] data);

    private static native int[] nativeDecodeArgb(byte[] data, int targetWidth, int targetHeight);
}
