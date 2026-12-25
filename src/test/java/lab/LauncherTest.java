package lab;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LauncherTest {
    @Test void compactSourceAndInstanceMain() throws Exception {
        launch(25, "Hello", "Hello from Java 25"); // JEP 512
    }

    @Test void originalSwitchGuardPreview() throws Exception {
        launch(17, "Switch17", "ADA"); // JEP 406
    }

    @Test void stringTemplateAndUnnamedClassPreview() throws Exception {
        launch(21, "Template21", "Hello Ada"); // JEPs 430 and 445
    }

    static void launch(int version, String example, String expected, String... options) throws Exception {
        String variable = "JAVA" + version + "_HOME";
        String home = version == 25 ? System.getProperty("java.home") : System.getenv(variable);
        assumeTrue(home != null, "Set " + variable + " for this historical preview");
        var executable = Path.of(home, "bin", "java");
        var source = Path.of("src/test/resources/examples", example + ".java");
        var command = new ProcessBuilder(executable.toString(), "--enable-preview", "--source",
                String.valueOf(version), source.toString());
        command.command().addAll(1, java.util.List.of(options));
        var process = command.redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Launcher timed out");
            assertEquals(0, process.exitValue());
            assertEquals(expected, new String(process.getInputStream().readAllBytes()).strip());
        } finally {
            process.destroyForcibly();
        }
    }
}
