package id.neotica.imageloader.decode;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DecodePolicyTest {

    @Test
    public void nonWebpAlwaysUsesBitmapFactory() {
        assertEquals(DecodePolicy.FACTORY_ONLY, DecodePolicy.strategyFor(ImageFormat.PNG, 3));
        assertEquals(DecodePolicy.FACTORY_ONLY, DecodePolicy.strategyFor(ImageFormat.JPEG, 18));
        assertEquals(DecodePolicy.FACTORY_ONLY, DecodePolicy.strategyFor(ImageFormat.GIF, 21));
        assertEquals(DecodePolicy.FACTORY_ONLY, DecodePolicy.strategyFor(ImageFormat.UNKNOWN, 18));
    }

    @Test
    public void webpBelowApi14UsesNativeDecoderFirst() {
        assertEquals(DecodePolicy.NATIVE_THEN_FACTORY, DecodePolicy.strategyFor(ImageFormat.WEBP, 3));
        assertEquals(DecodePolicy.NATIVE_THEN_FACTORY, DecodePolicy.strategyFor(ImageFormat.WEBP, 4));
        assertEquals(DecodePolicy.NATIVE_THEN_FACTORY, DecodePolicy.strategyFor(ImageFormat.WEBP, 10));
        assertEquals(DecodePolicy.NATIVE_THEN_FACTORY, DecodePolicy.strategyFor(ImageFormat.WEBP, 13));
    }

    @Test
    public void webpOnApi14PlusUsesBitmapFactoryFirst() {
        assertEquals(DecodePolicy.FACTORY_THEN_NATIVE, DecodePolicy.strategyFor(ImageFormat.WEBP, 14));
        assertEquals(DecodePolicy.FACTORY_THEN_NATIVE, DecodePolicy.strategyFor(ImageFormat.WEBP, 17));
        assertEquals(DecodePolicy.FACTORY_THEN_NATIVE, DecodePolicy.strategyFor(ImageFormat.WEBP, 18));
        assertEquals(DecodePolicy.FACTORY_THEN_NATIVE, DecodePolicy.strategyFor(ImageFormat.WEBP, 25));
    }
}
