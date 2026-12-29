package net.kdt.pojavlaunch.utils;
public final class JREUtils {
    public static native boolean dlopen(String path);
    public static native void setupBridgeWindow(android.view.Surface surface);
    public static native void releaseBridgeWindow();
}
