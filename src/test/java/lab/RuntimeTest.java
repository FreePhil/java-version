package lab;

import java.lang.module.ModuleFinder;
import java.nio.file.Path;
import java.nio.file.Files;
import org.junit.jupiter.api.io.TempDir;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class RuntimeTest {
    @Test void aheadOfTimeCacheCanBeCreatedAndReopened(@TempDir Path dir) throws Exception {
        // JEP 483 via the Java 25 training command (JEP 514).
        // Train on JVM startup only, then require a usable cache in the second process.
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var log = dir.resolve("startup.log");
        for (var flag : new String[]{"-XX:AOTCacheOutput=lesson.aot", "-XX:AOTCache=lesson.aot"}) {
            var process = new ProcessBuilder(java, flag, "-Xlog:aot", "-version")
                    .directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            try {
                assertTrue(process.waitFor(30, TimeUnit.SECONDS));
                assertEquals(0, process.exitValue(), Files.readString(log));
                assertTrue(Files.size(dir.resolve("lesson.aot")) > 0);
            } finally {
                process.destroyForcibly();
            }
        }
        assertTrue(Files.readString(log).contains("Opened AOT cache"));
    }

    @Test void g1CanBeSelected() throws Exception {
        // JEPs 423 and 475 are internal G1 improvements. This checks selection only.
        checkVm("UseG1GC", "-XX:+UseG1GC");
    }

    @Test void legacyZgcModeIsGone() throws Exception {
        // JEP 490. HotSpot 25 warns and ignores the obsolete selector.
        checkVm("Ignoring option ZGenerational", "-XX:-ZGenerational");
    }

    @Test void removedComponentsAreAbsent() {
        // JEPs 407 and 410. RMI itself is still available.
        assertThrows(ClassNotFoundException.class, () -> Class.forName("java.rmi.activation.Activatable"));
        assertTrue(ModuleFinder.ofSystem().find("java.rmi").isPresent());
        assertTrue(ModuleFinder.ofSystem().find("jdk.aot").isEmpty());
        assertTrue(ModuleFinder.ofSystem().find("jdk.internal.vm.compiler").isEmpty());
    }

    @Test void legacyApisAreMarkedForRemoval() throws Exception {
        // JEPs 398 and 411. Read metadata without installing a security manager.
        for (String type : new String[]{"java.applet.Applet", "java.lang.SecurityManager"}) {
            assertTrue(Class.forName(type).getAnnotation(Deprecated.class).forRemoval());
        }
    }

    @Test void compactHeadersCanBeEnabled() throws Exception {
        checkVm("UseCompactObjectHeaders", "-XX:+UseCompactObjectHeaders"); // 519
    }

    @Test void generationalShenandoahCanBeSelected() throws Exception {
        checkVm("ShenandoahGCMode", "-XX:+UseShenandoahGC", "-XX:ShenandoahGCMode=generational"); // 521
    }

    @Test void zgcIsGenerationalInJava25() throws Exception {
        checkVm("ZYoungGCThreads", "-XX:+UseZGC"); // 439 introduced the generational mode in 21
    }

    @Test void dynamicAgentLoadingCanBeDisabled() throws Exception {
        checkVm("EnableDynamicAgentLoading", "-XX:-EnableDynamicAgentLoading"); // 451
    }

    private void checkVm(String option, String... flags) throws Exception {
        var command = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.command().addAll(java.util.List.of(flags));
        command.command().addAll(java.util.List.of("-XX:+PrintCommandLineFlags", "-version"));
        var process = command.redirectErrorStream(true).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            var output = new String(process.getInputStream().readAllBytes());
            assumeFalse(output.contains("not supported") || output.contains("Unrecognized VM option"), output);
            assertEquals(0, process.exitValue(), output);
            assertTrue(output.contains(option), output);
        } finally {
            process.destroyForcibly();
        }
    }
}
