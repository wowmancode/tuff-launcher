# Tuff Launcher

**Stage 1 engineering probe for Android arm64.** The APK tests a separate OpenJDK process, a shader triangle and touch. It cannot sign in or launch Minecraft. No account, game assets, credentials or mods are included. Not affiliated with Mojang or Microsoft.

## Build

Use a Linux host with JDK 21 and an Android SDK. Set JAVA_HOME and ANDROID_HOME, then put the SDK command line tools and platform-tools on PATH. Review Google's terms when prompted.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "ndk;28.2.13676358" "platform-tools"
git clone https://github.com/wowmancode/tuff-launcher.git
cd tuff-launcher
./gradlew assembleDebug
./gradlew :runtime:testDebugUnitTest
```

The wrapper pins Gradle 8.11.1. Build and integration tests require HTTPS access to GitHub and dependency repositories. The tests exercise hash rejection and recovery from an interrupted runtime installation using the actual upstream files. They do not run Android code or test pack imports. To modify and relink the native bridge, edit bridge/src/main/jni and run the same build. Use your own debug signing key. The APK is app/build/outputs/apk/debug/app-debug.apk.

No credentials are required for the test. local.properties.example reserves ignored local.properties fields for a future Microsoft public client ID and CurseForge key. Neither is consumed. Never commit tokens, private keys or credentials. A distributed client cannot protect an embedded API secret.

## Test on a physical device

1. Use Android 10 or later with GLES 3, an arm64 OS and at least 400 MB free app storage. Enable USB debugging and connect exactly one test phone. Run the following from the project directory. Confirm the ABI list includes arm64-v8a and the page size is 4096. A 16384 result blocks this probe.

```sh
adb devices -l
adb shell getprop ro.product.cpu.abilist
adb shell getconf PAGE_SIZE
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.tuff.app/.MainActivity
```

2. Tap **Run graphics test** on Wi-Fi. The first run fetches about 54 MB from GitHub. For an interruption test run `adb shell am force-stop dev.tuff.app` during download, reopen the app and retry. A partial runtime must be discarded. Downloads restart from zero.
3. Expect OpenJDK 21.0.1 and a renderer string above a colored triangle on a dark surface. A center pixel readback checks the initial draw. Drag through all four quadrants and confirm the triangle follows. A crash, timeout, blank display, missing readback or static triangle is a failure. Record model, Android release, GPU and observed result.
4. Confirm separate PIDs using `adb shell pidof dev.tuff.app` and `adb shell pidof dev.tuff.app:game`. Press Back. The game process should exit. Enable airplane mode and repeat the test to exercise the cached runtime. After a crash inspect `adb logcat -b crash -d` locally. Review for personal information before sharing any logs.
5. On a 16 KB phone verify the warning disables launch. For static checks run `python3 scripts/check-elf.py app/build/outputs/apk/debug/app-debug.apk`. To check downloaded native libraries, use `adb exec-out run-as dev.tuff.app tar cf - no_backup/probe-b0c24f8-1 > /tmp/tuff-ports.tar` on a test install, extract into an empty private directory and pass that directory to the script. It exits nonzero on incompatible PT_LOAD or GNU_RELRO. The bridge is built with 16 KB alignment. AndroidX graphics path and several downloaded libraries fail the full check.

## Architecture and boundaries

* **app** contains a minimal landscape Compose/Material 3 screen. A non-exported activity in :game owns the surface and ends the process on surface loss. Both processes share an app UID. This is crash isolation, not a security sandbox.
* **runtime** pins and verifies test assets before unpacking to app-private storage. The JDK archive reader only accepts the pinned file layout. Regular files become read-only before loading. A same-directory rename publishes the complete installation. No generic archive import is implemented.
* **bridge** loads JLI in-process, binds ANativeWindow and queues cursor input. **lwjgl** compiles the probe to a JVM JAR outside DEX. **renderers** selects the MobileGlues EGL path. See [JNI contract](JNI.md) and [sources, licenses and changes](THIRD_PARTY.md).
* Android [restricts executing writable app-home programs](https://developer.android.com/about/versions/10/behavior-changes-10#execute-permission). This diagnostic uses dlopen and JLI, never execve. Device linker policy, coexistence of ART and HotSpot, JIT, EGL and input still require hardware testing. Review [dynamic code loading](https://developer.android.com/privacy-and-security/risks/dynamic-code-loading) before distribution through any store. See [16 KB requirements](https://developer.android.com/guide/practices/page-sizes).

## Remaining gates

No physical device results yet. The JRE is an older diagnostic build. Do not run untrusted code or supply account data. The next gate is a working touch triangle, then a minimal owned vanilla session from Mojang servers. Ownership verification must precede that first game launch even though full account management is scheduled later. Full UI waits for a real vanilla world. Loaders, instances, packs, tuning, crash help and control profiles remain unimplemented. There are no FPS, 1% low, RAM or load time results. No claim of Vulkan or Minecraft compatibility is made.
