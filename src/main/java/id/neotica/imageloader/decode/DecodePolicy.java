package id.neotica.imageloader.decode;

public final class DecodePolicy {

    public static final int FACTORY_ONLY = 0;
    public static final int FACTORY_THEN_NATIVE = 1;
    public static final int NATIVE_THEN_FACTORY = 2;

    private DecodePolicy() {
    }

    public static int strategyFor(int format, int sdkLevel) {
        if (format != ImageFormat.WEBP) {
            return FACTORY_ONLY;
        }
        if (sdkLevel < 14) {
            return NATIVE_THEN_FACTORY;
        }
        return FACTORY_THEN_NATIVE;
    }
}
