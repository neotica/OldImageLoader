package id.neotica.imageloader;

public final class SdkLevel {

    private SdkLevel() {
    }

    public static int get() {
        try {
            return Integer.parseInt(android.os.Build.VERSION.SDK);
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
