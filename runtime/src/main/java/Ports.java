package dev.tuff.runtime;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.function.Consumer;
import java.util.zip.ZipFile;
import javax.net.ssl.HttpsURLConnection;
import org.tukaani.xz.XZInputStream;

/** Only accepts the pinned diagnostic bundle. Never use for modpacks. */
public final class Ports {
    private static final String AM = "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/b0c24f8b7646aeda6dba23bdbb1c71d778ef904f/app_pojavlauncher/";
    private static final String BINDINGS = AM + "src/main/assets/components/lwjgl3/3.3.3/";
    private static final String JRE = "https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/download/download_jre21/jre21-android-arm64.tar.xz";
    private static final int LIMIT = 64 * 1024 * 1024;

    private static File fetch(File dir, String name, String url, String hash) throws Exception {
        File file = new File(dir, name);
        HttpsURLConnection c = (HttpsURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        try (InputStream in = c.getInputStream(); OutputStream out = Files.newOutputStream(file.toPath())) {
            byte[] bytes = new byte[65536];
            int total = 0;
            for (int n; (n = in.read(bytes)) != -1;) {
                if ((total += n) > LIMIT) throw new IOException("Download too large");
                sha.update(bytes, 0, n);
                out.write(bytes, 0, n);
            }
        } finally {
            c.disconnect();
        }
        verify(name, sha.digest(), hash);
        if (!file.setReadOnly()) throw new IOException("Cannot protect " + name);
        return file;
    }

    static void verify(String name, byte[] digest, String hash) throws IOException {
        StringBuilder actual = new StringBuilder();
        for (byte b : digest) actual.append(String.format("%02x", b & 255));
        if (!hash.contentEquals(actual)) throw new IOException("Checksum mismatch for " + name);
    }

    private static void copy(InputStream in, File target, long count) throws IOException {
        if (count < 0 || count > 160L << 20) throw new IOException("Invalid file size");
        Files.createDirectories(target.getParentFile().toPath());
        try (OutputStream out = Files.newOutputStream(target.toPath())) {
            byte[] buffer = new byte[65536];
            while (count > 0) {
                int n = in.read(buffer, 0, (int)Math.min(count, buffer.length));
                if (n < 0) throw new EOFException();
                out.write(buffer, 0, n);
                count -= n;
            }
        }
        if (!target.setReadOnly()) throw new IOException("Cannot protect runtime");
    }

    private static void extractJre(File archive, File root) throws IOException {
        try (DataInputStream in = new DataInputStream(new XZInputStream(
                new BufferedInputStream(new FileInputStream(archive)), 98304))) {
            byte[] h = new byte[512];
            long remaining = 180L << 20;
            for (int entries = 0; entries < 4096; entries++) {
                in.readFully(h);
                if (h[0] == 0) return;
                String path = new String(h, 0, 100, "UTF-8").trim();
                long size = Long.parseLong(new String(h, 124, 12, "US-ASCII").trim(), 8);
                if (size < 0 || (remaining -= size) < 0) throw new IOException("JRE too large");
                if (h[156] == '0' || h[156] == 0) {
                    File file = new File(root, path).getCanonicalFile();
                    if (!file.getPath().startsWith(root.getCanonicalPath() + "/"))
                        throw new IOException("Invalid JRE path");
                    copy(in, file, size);
                } else if (size != 0 || (h[156] != '5' && h[156] != '2')) {
                    throw new IOException("Unsupported JRE entry");
                }
                int padding = (int)((512 - size % 512) % 512);
                in.readFully(h, 0, padding);
            }
            throw new IOException("Too many entries");
        }
    }

    private static void natives(File dir, File aar, String... paths) throws IOException {
        try (ZipFile zip = new ZipFile(aar)) {
            for (String path : paths) {
                var entry = zip.getEntry(path);
                if (entry == null) throw new IOException("Missing " + path);
                try (InputStream in = zip.getInputStream(entry)) {
                    copy(in, new File(dir, new File(path).getName()), entry.getSize());
                }
            }
        }
        Files.delete(aar.toPath());
    }

    public static File install(File base, Consumer<String> progress) throws Exception {
        File ready = new File(base, "probe-b0c24f8-1");
        if (ready.isDirectory()) return ready;
        File dir = new File(base, "probe.partial");
        clear(dir);
        Files.createDirectories(dir.toPath());
        progress.accept("Downloading OpenJDK 21");
        File archive = fetch(dir, "java.tar.xz", JRE, "8d41ec401ee59f7722df60ed991f81ad146e130452804bfdd8a05d3436f7bbfe");
        progress.accept("Unpacking verified OpenJDK");
        extractJre(archive, new File(dir, "jdk"));
        Files.delete(archive.toPath());
        progress.accept("Downloading LWJGL and GLFW");
        fetch(dir, "core.jar", BINDINGS+"lwjgl.jar", "c26bc7db30a3414d907530eb3128c582612c10674328408e560feb5444ceefd1");
        fetch(dir, "gl.jar", BINDINGS+"lwjgl-3.3.3-merged-modules.jar", "0a97734791d9ccff1ac86db466f6aeabcf98189f9f17408b376163b63fb478ba");
        String prefix = "assets/components/lwjgl-3.3.3-natives/arm64-v8a/";
        natives(dir, fetch(dir, "native.aar", AM+"libs/lwjgl-3.3.3-natives-release.aar",
            "3ec756806be63e5446964464777146d7c87660d3d4e238d5b74c76d68d6070d7"),
            prefix+"liblwjgl.so", prefix+"liblwjgl_opengl.so");
        progress.accept("Downloading MobileGlues");
        natives(dir, fetch(dir, "gl.aar", AM+"libs/MobileGlues-release.aar",
            "08e901726be96558c3193ec61aad1d0543c7fb237fcbe5a553e4ac8e07f17612"), "jni/arm64-v8a/libmobileglues.so");
        if (!dir.renameTo(ready)) throw new IOException("Runtime install failed");
        return ready;
    }

    private static void clear(File file) throws IOException {
        if (!file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) clear(child);
        Files.delete(file.toPath());
    }
}
