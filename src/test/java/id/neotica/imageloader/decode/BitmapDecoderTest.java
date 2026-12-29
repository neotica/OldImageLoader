package id.neotica.imageloader.decode;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BitmapDecoderTest {

    @Test
    public void sampleSizeIsOneWhenSourceFits() {
        assertEquals(1, BitmapDecoder.calculateInSampleSize(100, 100, 100, 100));
        assertEquals(1, BitmapDecoder.calculateInSampleSize(50, 80, 100, 100));
    }

    @Test
    public void sampleSizeDoublesUntilWithinRequest() {
        assertEquals(2, BitmapDecoder.calculateInSampleSize(200, 200, 100, 100));
        assertEquals(4, BitmapDecoder.calculateInSampleSize(400, 400, 100, 100));
        assertEquals(1, BitmapDecoder.calculateInSampleSize(800, 400, 400, 400));
        assertEquals(2, BitmapDecoder.calculateInSampleSize(1600, 800, 400, 400));
        assertEquals(4, BitmapDecoder.calculateInSampleSize(1600, 1200, 400, 300));
    }

    @Test
    public void invalidDimensionsFallBackToOne() {
        assertEquals(1, BitmapDecoder.calculateInSampleSize(0, 100, 100, 100));
        assertEquals(1, BitmapDecoder.calculateInSampleSize(100, 100, 0, 0));
    }
}
