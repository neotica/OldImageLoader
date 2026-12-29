package id.neotica.imageloader.decode;

import java.io.File;
import java.io.FileInputStream;

public final class ImageFormat {

    public static final int UNKNOWN = 0;
    public static final int WEBP = 1;
    public static final int PNG = 2;
    public static final int JPEG = 3;
    public static final int GIF = 4;

    private static final int HEADER_SIZE = 16;

    private ImageFormat() {
    }

    public static int detectFile(File file) {
        if (file == null || !file.isFile()) {
            return UNKNOWN;
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            byte[] header = new byte[HEADER_SIZE];
            int total = 0;
            while (total < header.length) {
                int read = in.read(header, total, header.length - total);
                if (read == -1) {
                    break;
                }
                total += read;
            }
            return detect(header, total);
        } catch (Throwable ignored) {
            return UNKNOWN;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static int detect(byte[] header) {
        return detect(header, header == null ? 0 : header.length);
    }

    public static int detect(byte[] header, int length) {
        if (header == null) {
            return UNKNOWN;
        }
        int max = Math.min(length, header.length);
        if (matches(header, max, 0, "RIFF") && matches(header, max, 8, "WEBP")) {
            return WEBP;
        }
        if (max >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47
                && header[4] == 0x0D
                && header[5] == 0x0A
                && header[6] == 0x1A
                && header[7] == 0x0A) {
            return PNG;
        }
        if (max >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            return JPEG;
        }
        if (max >= 6
                && header[0] == 'G'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == '8'
                && (header[4] == '7' || header[4] == '9')
                && header[5] == 'a') {
            return GIF;
        }
        return UNKNOWN;
    }

    private static boolean matches(byte[] data, int length, int offset, String ascii) {
        if (length < offset + ascii.length()) {
            return false;
        }
        for (int i = 0; i < ascii.length(); i++) {
            if (data[offset + i] != (byte) ascii.charAt(i)) {
                return false;
            }
        }
        return true;
    }
}
