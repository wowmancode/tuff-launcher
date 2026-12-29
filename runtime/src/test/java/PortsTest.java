package dev.tuff.runtime;

import java.io.*;
import java.nio.file.Files;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PortsTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    @Test public void rejectsBadHash() throws Exception {
        assertThrows(IOException.class, () -> Ports.verify("test", new byte[32], "aa".repeat(32)));
    }

    @Test public void recoversInterruptedInstallAndReusesVerifiedTree() throws Exception {
        File base = directory.getRoot();
        File stale = new File(base, "probe.partial/jdk/lib/modules");
        Files.createDirectories(stale.getParentFile().toPath());
        Files.write(stale.toPath(), "partial".getBytes());
        File ready = Ports.install(base, System.out::println);
        assertFalse(stale.exists());
        assertTrue(new File(ready, "jdk/lib/modules").length() > 1000000);
        assertTrue(new String(Files.readAllBytes(new File(ready, "jdk/release").toPath())).contains("21.0.1"));
        for (String name : new String[]{"core.jar","gl.jar","liblwjgl.so","liblwjgl_opengl.so",
                "libmobileglues.so","jdk/lib/libjli.so","jdk/lib/server/libjvm.so"}) {
            assertTrue(name, new File(ready, name).isFile());
        }
        assertEquals(ready, Ports.install(base, ignored -> fail("Unexpected network access")));
    }
}
