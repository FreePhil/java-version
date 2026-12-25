package lab;

import com.sun.net.httpserver.SimpleFileServer;
import java.net.*;
import java.net.http.*;
import java.net.spi.InetAddressResolver;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class Java18Test {
    @Test void defaultEncodingIsUtf8() {
        // JEP 400. The euro sign occupies three UTF-8 bytes.
        assertEquals(StandardCharsets.UTF_8, Charset.defaultCharset());
        assertEquals(3, "€".getBytes().length);
    }

    @Test void simpleServerServesOnlyTheTemporaryDirectory(@TempDir Path root) throws Exception {
        // JEP 408. Port zero lets the OS allocate a free loopback port.
        Files.writeString(root.resolve("lesson.txt"), "hello");
        var server = SimpleFileServer.createFileServer(new InetSocketAddress("127.0.0.1", 0),
                root, SimpleFileServer.OutputLevel.NONE);
        server.start();
        try (var client = HttpClient.newHttpClient()) {
            var base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var request = HttpRequest.newBuilder(base.resolve("/lesson.txt")).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            assertEquals("hello", response.body());
            var missing = HttpRequest.newBuilder(base.resolve("/missing")).build();
            assertEquals(404, client.send(missing, HttpResponse.BodyHandlers.discarding()).statusCode());
        } finally {
            server.stop(0);
        }
    }

    @Test void javadocRendersAnInlineSnippet(@TempDir Path dir) throws Exception {
        // JEP 413. Generate real documentation and check the rendered HTML.
        var html = renderDocs(dir, """
                /** Example
                 * {@snippet :
                 * int answer = 42;
                 * }
                 */
                """);
        assertTrue(html.contains("int answer = 42;"));
        assertFalse(html.contains("{@snippet"));
    }

    static String renderDocs(Path dir, String comment) throws Exception {
        var source = Files.writeString(dir.resolve("Lesson.java"), comment + "public class Lesson {}");
        var javadoc = ToolProvider.findFirst("javadoc").orElseThrow();
        assertEquals(0, javadoc.run(System.out, System.err, "-quiet", "-notimestamp",
                "-d", dir.toString(), source.toString()));
        return Files.readString(dir.resolve("Lesson.html"));
    }

    @Test void reflectionStillInvokesMethods() throws Exception {
        // JEP 416 changed the implementation behind this public contract.
        var method = String.class.getMethod("repeat", int.class);
        assertEquals("abcabc", method.invoke("abc", 2));
    }

    @Test void resolverCanAnswerWithoutPublicDns() throws Exception {
        // JEP 418. Exercise a resolver directly without changing JVM-wide DNS.
        InetAddressResolver resolver = new InetAddressResolver() {
            final byte[] address = {127, 0, 0, 1};

            public Stream<InetAddress> lookupByName(String host, LookupPolicy policy) throws UnknownHostException {
                if (!host.equals("lesson.test") || (policy.characteristics() & LookupPolicy.IPV4) == 0)
                    throw new UnknownHostException(host);
                return Stream.of(InetAddress.getByAddress(host, address));
            }

            public String lookupByAddress(byte[] bytes) throws UnknownHostException {
                if (!java.util.Arrays.equals(bytes, address)) throw new UnknownHostException();
                return "lesson.test";
            }
        };
        var ipv4 = InetAddressResolver.LookupPolicy.of(InetAddressResolver.LookupPolicy.IPV4);
        var result = resolver.lookupByName("lesson.test", ipv4).findFirst().orElseThrow();
        assertEquals("127.0.0.1", result.getHostAddress());
        assertEquals("lesson.test", resolver.lookupByAddress(result.getAddress()));
        assertThrows(UnknownHostException.class, () -> resolver.lookupByName("missing.test", ipv4));
    }

    @Test void finalizationIsMarkedForRemoval() throws Exception {
        // JEP 421. Prefer deterministic cleanup with try-with-resources.
        assertTrue(Object.class.getDeclaredMethod("finalize").getAnnotation(Deprecated.class).forRemoval());
    }

    @Test void switchHandlesNullExplicitly() {
        // JEP 420, using today's syntax.
        Object input = null;
        String result = switch (input) {
            case null -> "missing";
            case String text -> text;
            default -> "other";
        };
        assertEquals("missing", result);
    }
}
