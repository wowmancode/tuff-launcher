package dev.tuff.bridge

import android.view.Surface
import com.oracle.dalvik.VMLauncher
import net.kdt.pojavlaunch.utils.JREUtils
import org.lwjgl.glfw.CallbackBridge

interface Bridge {
    fun start(surface: Surface, dpi: Float, libraries: List<String>, args: List<String>): Int
    fun cursor(x: Float, y: Float)
}

class AmethystBridge : Bridge {
    @Volatile private var attached = false

    override fun start(surface: Surface, dpi: Float, libraries: List<String>, args: List<String>): Int {
        CallbackBridge.dpi = dpi
        System.loadLibrary("pojavexec")
        for (library in libraries) {
            check(JREUtils.dlopen(library)) { "Cannot load ${library.substringAfterLast('/')}" }
        }
        check(surface.isValid) { "Window closed" }
        JREUtils.setupBridgeWindow(surface)
        CallbackBridge.nativeSetUseInputStackQueue(true)
        attached = true
        return try {
            VMLauncher.launchJVM(args.toTypedArray())
        } finally {
            attached = false
            JREUtils.releaseBridgeWindow()
        }
    }

    override fun cursor(x: Float, y: Float) {
        if (attached) CallbackBridge.nativeSendCursorPos(x, y)
    }
}
