package id.neotica.imageloader.decode;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;

import id.neotica.imageloader.ImageSize;
import id.neotica.imageloader.SdkLevel;

public final class BitmapDecoder {

    private static final long MAX_NATIVE_FILE_BYTES = 16L * 1024L * 1024L;

    public Bitmap decode(File file, ImageSize targetSize) {
        if (file == null || !file.isFile()) {
            return null;
        }
        int format = ImageFormat.detectFile(file);
        int strategy = DecodePolicy.strategyFor(format, SdkLevel.get());

        if (strategy == DecodePolicy.FACTORY_ONLY) {
            return decodeWithFactory(file, targetSize);
        }
        if (strategy == DecodePolicy.NATIVE_THEN_FACTORY) {
            Bitmap nativeBitmap = decodeWithNative(file, targetSize);
            if (nativeBitmap != null) {
                return nativeBitmap;
            }
            return decodeWithFactory(file, targetSize);
        }
        Bitmap factoryBitmap = decodeWithFactory(file, targetSize);
        if (factoryBitmap != null) {
            return factoryBitmap;
        }
        return decodeWithNative(file, targetSize);
    }

    private Bitmap decodeWithFactory(File file, ImageSize targetSize) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            int sampleSize = calculateInSampleSize(
                    bounds.outWidth, bounds.outHeight,
                    targetSize.getWidth(), targetSize.getHeight());
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sampleSize;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;

            Bitmap decoded = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
            if (decoded == null) {
                return null;
            }
            return scaleToFit(decoded, targetSize);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Bitmap decodeWithNative(File file, ImageSize targetSize) {
        if (!WebPDecoder.isAvailable()) {
            return null;
        }
        if (file.length() <= 0 || file.length() > MAX_NATIVE_FILE_BYTES) {
            return null;
        }
        FileInputStream in = null;
        try {
            byte[] data = new byte[(int) file.length()];
            in = new FileInputStream(file);
            int offset = 0;
            while (offset < data.length) {
                int read = in.read(data, offset, data.length - offset);
                if (read == -1) {
                    break;
                }
                offset += read;
            }
            if (offset != data.length) {
                return null;
            }
            return WebPDecoder.decodeScaled(data, targetSize.getWidth(), targetSize.getHeight());
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static int calculateInSampleSize(int srcWidth, int srcHeight, int reqWidth, int reqHeight) {
        if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) {
            return 1;
        }
        int sampleSize = 1;
        while ((srcWidth / (sampleSize * 2)) >= reqWidth
                && (srcHeight / (sampleSize * 2)) >= reqHeight) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private static Bitmap scaleToFit(Bitmap bitmap, ImageSize targetSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= targetSize.getWidth() && height <= targetSize.getHeight()) {
            return bitmap;
        }
        float scale = Math.min(
                (float) targetSize.getWidth() / width,
                (float) targetSize.getHeight() / height);
        int newWidth = Math.max(1, Math.round(width * scale));
        int newHeight = Math.max(1, Math.round(height * scale));
        if (newWidth >= width && newHeight >= height) {
            return bitmap;
        }
        try {
            Bitmap scaled = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
            if (scaled != bitmap) {
                bitmap.recycle();
            }
            return scaled;
        } catch (Throwable ignored) {
            return bitmap;
        }
    }
}
