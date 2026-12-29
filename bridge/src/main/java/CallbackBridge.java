package org.lwjgl.glfw;

/** ART half of the upstream input ABI. Clipboard and controllers are disabled in the probe. */
public final class CallbackBridge {
    public static float dpi;
    public static volatile boolean grabbed;
    public static String accessAndroidClipboard(int action, String text) { return null; }
    public static void onGrabStateChanged(boolean state) { grabbed = state; }
    public static void onDirectInputEnable() { throw new UnsupportedOperationException("No gamepad in probe"); }
    public static float getAndroidDPI() { return dpi; }
    public static boolean notifyLauncher(int type, int[] data) { return false; }

    public static native void nativeSetUseInputStackQueue(boolean enabled);
    public static native boolean nativeSendChar(char value);
    public static native boolean nativeSendCharMods(char value, int mods);
    public static native void nativeSendKey(int key, int scancode, int action, int mods);
    public static native void nativeSendCursorPos(float x, float y);
    public static native void nativeSendMouseButton(int button, int action, int mods);
    public static native void nativeSendScroll(double x, double y);
    public static native void nativeSendScreenSize(int width, int height);
}
