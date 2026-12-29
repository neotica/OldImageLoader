package id.neotica.imageloader.decode;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ImageFormatTest {

    @Test
    public void detectsWebp() {
        byte[] header = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
        assertEquals(ImageFormat.WEBP, ImageFormat.detect(header));
    }

    @Test
    public void detectsPng() {
        byte[] header = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        assertEquals(ImageFormat.PNG, ImageFormat.detect(header));
    }

    @Test
    public void detectsJpeg() {
        byte[] header = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        assertEquals(ImageFormat.JPEG, ImageFormat.detect(header));
    }

    @Test
    public void detectsGif() {
        byte[] header = "GIF89a".getBytes();
        assertEquals(ImageFormat.GIF, ImageFormat.detect(header));
    }

    @Test
    public void unknownForShortOrGarbageData() {
        assertEquals(ImageFormat.UNKNOWN, ImageFormat.detect(new byte[0]));
        assertEquals(ImageFormat.UNKNOWN, ImageFormat.detect(null));
        assertEquals(ImageFormat.UNKNOWN, ImageFormat.detect("RIFF1234NOPE".getBytes()));
    }
}
