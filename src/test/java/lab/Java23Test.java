package lab;

import module java.base;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class Java23Test {
    @Test void markdownCommentsRenderAsHtml(@TempDir Path dir) throws Exception {
        // JEP 467. The module import above supplies Path and Files (JEP 476).
        String html = Java18Test.renderDocs(dir, "/// A **bold** lesson with `code`.\n");
        assertTrue(html.contains("<strong>bold</strong>"));
        assertTrue(html.contains("<code>code</code>"));
    }

    @Test void primitivePatternsRejectLossOfPrecision() {
        // JEP 455. Float can represent consecutive integers only up to 2^24.
        int exact = 16_777_216;
        int rounded = exact + 1;
        assertTrue(exact instanceof float);
        assertFalse(rounded instanceof float);
        assertEquals((float) exact, (float) rounded);
    }

    @Test void slidingWindowsOverlap() {
        // JEP 473
        var pairs = Stream.of(2, 4, 6).gather(Gatherers.windowSliding(2)).toList();
        assertEquals(List.of(List.of(2, 4), List.of(4, 6)), pairs);
    }

    @Test void classFileModelExposesSuperclass() throws Exception {
        // JEP 466
        try (var bytes = String.class.getResourceAsStream("String.class")) {
            var model = ClassFile.of().parse(bytes.readAllBytes());
            assertEquals("java/lang/Object", model.superclass().orElseThrow().asInternalName());
        }
    }

    @Test void unsafeMemoryAccessIsMarkedForRemoval() throws Exception {
        // JEP 471. Read metadata without using an unsafe memory operation.
        var method = Class.forName("sun.misc.Unsafe").getMethod("getInt", long.class);
        assertTrue(method.getAnnotation(Deprecated.class).forRemoval());
    }

    static abstract class Base {
        Base() { assertEquals("ready", status()); }
        abstract String status();
    }

    static class Child extends Base {
        final String state;
        Child(String state) {
            this.state = state; // JEP 482. Set a field before the superclass observes it.
            super();
        }
        @Override String status() { return state; }
    }

    @Test void superclassCanObserveAnEarlyFieldAssignment() {
        assertEquals("ready", new Child("ready").status());
    }

    @Test void nestedTasksSeeTheNearestBinding() throws Exception {
        // JEPs 480 and 481
        var language = ScopedValue.<String>newInstance();
        var result = ScopedValue.where(language, "en").call(() -> {
            try (var outer = StructuredTaskScope.open()) {
                var task = outer.fork(() -> ScopedValue.where(language, "fr").call(() -> {
                    try (var inner = StructuredTaskScope.open()) {
                        var child = inner.fork(language::get);
                        inner.join();
                        return child.get();
                    }
                }));
                outer.join();
                return language.get() + "/" + task.get();
            }
        });
        assertEquals("en/fr", result);
    }
}
