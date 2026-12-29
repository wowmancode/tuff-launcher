package dev.tuff.app

import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.system.Os
import android.system.OsConstants
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.tuff.bridge.AmethystBridge
import dev.tuff.bridge.Bridge
import dev.tuff.lwjgl.Lwjgl333
import dev.tuff.renderers.MobileGlues
import dev.tuff.runtime.AndroidJdk21
import java.io.File
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val supported = Os.sysconf(OsConstants._SC_PAGESIZE) == 4096L
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFABF48E))) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(24.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                        Alignment.CenterHorizontally) {
                        Text("Tuff Launcher", style = MaterialTheme.typography.headlineLarge)
                        Text("Stage 1  /  OpenJDK + LWJGL touch test")
                        if (supported) {
                            Text("First run downloads about 54 MB from GitHub. Drag to move the triangle.")
                            Button(onClick = { startActivity(Intent(this@MainActivity, ProbeActivity::class.java)) }) {
                                Text("Run graphics test")
                            }
                        } else Text("These graphics ports require 4 KB pages. This device is unsupported.")
                        Text("Not affiliated with Mojang or Microsoft", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

class ProbeActivity : ComponentActivity(), SurfaceHolder.Callback {
    private val bridge: Bridge = AmethystBridge()
    private lateinit var label: TextView
    private var started = false
    private val status by lazy { File(cacheDir, "probe-status") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val display = SurfaceView(this).apply {
            holder.addCallback(this@ProbeActivity)
            setOnTouchListener { _, event ->
                bridge.cursor(event.x, event.y)
                true
            }
        }
        label = TextView(this).apply {
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(0xBB101C20.toInt())
            setPadding(32, 20, 32, 20)
        }
        setContentView(FrameLayout(this).apply {
            addView(display)
            addView(label, FrameLayout.LayoutParams(-2, -2))
        })
    }

    private fun report(message: String) = runOnUiThread { label.text = message }

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (started || width <= 0 || height <= 0) return
        started = true
        thread(name = "Tuff-JLI") {
            try {
                val root = AndroidJdk21.install(noBackupFilesDir, ::report)
                val probe = File(root, "triangle.jar")
                if (probe.exists()) check(probe.delete())
                assets.open("triangle.jar").use { input ->
                    probe.outputStream().use { input.copyTo(it) }
                }
                check(probe.setReadOnly())
                val home = "$root/jdk"
                val nativeDir = applicationInfo.nativeLibraryDir
                val renderer = MobileGlues.library(root)
                val environment = MobileGlues.environment(root) + mapOf(
                    "JAVA_HOME" to home, "HOME" to filesDir.path, "TMPDIR" to cacheDir.path,
                    "POJAV_NATIVEDIR" to nativeDir,
                    "LD_LIBRARY_PATH" to "$home/lib/server:$home/lib:$root:$nativeDir"
                )
                environment.forEach { (key, value) -> Os.setenv(key, value, true) }
                val args = listOf("$home/bin/java", "-Dos.name=Linux", "-Djava.home=$home", "-Duser.home=$filesDir",
                    "-Djava.io.tmpdir=$cacheDir", "-Xmx256m") +
                    Lwjgl333.arguments(root, nativeDir, renderer, width, height) +
                    listOf("Triangle", "$width", "$height", status.path)
                status.delete()
                report("Starting Java")
                val observer = thread(isDaemon = true) {
                    try {
                        while (true) {
                            if (status.isFile) {
                                val text = status.readText().take(300)
                                if (text.isNotBlank()) report(text)
                            }
                            Thread.sleep(500)
                        }
                    } catch (_: InterruptedException) { }
                }
                try {
                    val result = bridge.start(holder.surface, resources.displayMetrics.xdpi,
                        AndroidJdk21.libraries(root) + renderer, args)
                    report("Java exited ($result)  " + if (status.exists()) status.readText().take(300) else "")
                } finally {
                    observer.interrupt()
                }
            } catch (error: Throwable) {
                report("Test stopped · ${error.javaClass.simpleName}  ${error.message.orEmpty().take(200)}\nBack to retry")
            }
        }
    }

    // Never reuse a HotSpot process or draw into a detached Android surface.
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        finish()
        Process.killProcess(Process.myPid())
    }
}
