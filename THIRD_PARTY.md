# Component ledger

The stage 1 APK contains the native bridge, Tuff's JVM test JAR and Android dependencies. The app fetches the JRE, bindings and renderer from their publishers on the first test. These external binaries are excluded from the APK and repository. See `runtime/src/main/java/Ports.java` for immutable SHA-256 pins. Gradle also validates the two compile-time JARs in `lwjgl/build.gradle`. A changed GitHub release asset fails closed.

## Included and fetched

* [Amethyst-Android b0c24f8b7646aeda6dba23bdbb1c71d778ef904f](https://github.com/AngelAuraMC/Amethyst-Android/tree/b0c24f8b7646aeda6dba23bdbb1c71d778ef904f/app_pojavlauncher/src/main/jni) by AngelAuraMC and PojavLauncher contributors. LGPL v3 except separately marked files. The corresponding modified C source is in bridge/src/main/jni. Changes dated December 2026 apply to egl_bridge.c, ctxbridges/bridge_tbl.h, ctxbridges/gl_bridge.c, input_bridge_v3.c, utils.c and jre_launcher.c. Removed namespace escapes, hooks, signal changes, SDL, exec, Vulkan/OSMesa and unrelated utilities. Adjusted initialization failures, format strings and argument cleanup. Replaced the loader and build recipe. Preserved entry point names. Upstream header and helper sources retained under their existing terms.
* jre_launcher.c retains Oracle's GPL v2 header and Classpath exception, extended to this modified launcher file. Its independent callers use the specified interface. See notices/OpenJDK. Amethyst LGPL terms and GPL texts are under notices. Source in this tag permits rebuilding the bridge and relinking the APK. Modification for personal use and reverse engineering for debugging those modifications are permitted. No warranty.
* [Android OpenJDK build](https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/tag/download_jre21), jre21-android-arm64.tar.xz, 21.0.1-internal-adhoc.runner.openjdk-21. GPL v2 with Classpath exception where designated and additional terms under legal/. Build repository HEAD observed at f03a5a05d76394bc3e91317e9ff4b8c21e5cb802, exact artifact build commit unconfirmed. No binary modifications. Install regular files only. This old JRE is for the bundled probe only.
* [LWJGL 3.3.3](https://github.com/LWJGL/lwjgl3/tree/3.3.3) BSD-3-Clause. Amethyst revision above supplies lwjgl.jar, lwjgl-3.3.3-merged-modules.jar (including the replacement GLFW and Android utility classes) and two arm64 libraries from lwjgl-3.3.3-natives-release.aar. Keep Amethyst's LGPL v3, LWJGL BSD and Android Apache 2.0 notices. No changes. No LWJGLX JAR.
* MobileGlues-release.aar from the same Amethyst revision, libmobileglues.so only, unmodified. [MobileGL-Dev source](https://github.com/MobileGL-Dev/MobileGlues/tree/e341beb88fea57e9e4153d36efa0ba1333f77dc0) LGPL v2.1. That source revision identifies the license reviewed, not a proven AAR build. Do not mirror the binary without matching source and a further license review.
* [XZ for Java 1.10](https://github.com/tukaani-project/xz-java/tree/v1.10) 0BSD, unmodified. [AndroidX](https://developer.android.com/jetpack/androidx) Activity Compose 1.10.1 and Material 3 1.3.2, Kotlin 2.1.20, Android Gradle plugin 8.9.2 and Gradle wrapper 8.11.1 use Apache 2.0. JUnit 4.13.2 (EPL 1.0) is test-only. Use ./gradlew :app:dependencies for the resolved graph.

## Deferred candidates

No following artifact is included or loaded. Amethyst revision references identify containers only.

| Candidate | Reference | Review |
|---|---|---|
| LWJGLX | Amethyst 3.3.3 lwjgl-lwjglx.jar | Upstream README reports unknown license. Exclude until resolved. |
| OpenAL Soft | openal-soft-release.aar in Amethyst | [OpenAL Soft 5408cdb](https://github.com/kcat/openal-soft/blob/5408cdb7af1e17f6cd0640c45dd599d134a0246b/COPYING) has GNU Library GPL v2 text. Verify exact binary and component terms. |
| GL4ES | [AngelAuraMC/gl4es](https://github.com/AngelAuraMC/gl4es) | MIT per Amethyst, revision unavailable. |
| Krypton Wrapper | [NG-GL4ES 6e153a1](https://github.com/BZLZHH/NG-GL4ES/tree/6e153a1622a8d9ef903f7975aafbef2453571bab) | MIT, candidate source only. |
| Mesa Zink | kopper-zink-release.aar in Amethyst | [Mesa license inventory](https://docs.mesa3d.org/license.html) varies by file. Build revision, dependencies and notices unresolved. |
