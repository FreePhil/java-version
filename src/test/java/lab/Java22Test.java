package lab;

import java.lang.classfile.ClassFile;
import java.lang.foreign.*;
import java.util.*;
import java.util.concurrent.StructuredTaskScope;
import java.util.stream.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java22Test {
    @Test void formattedTemplatesUseTheEarlierCompatiblePreview() throws Exception {
        // JEP 459 retained this syntax from 21. It was withdrawn after 22.
        LauncherTest.launch(21, "Format21", "Order 007", "-Duser.language=en");
    }

    @Test void launcherFindsSiblingSourceFiles() throws Exception {
        // JEPs 458 and 463. Only Receipt.java is passed to the launcher.
        LauncherTest.launch(25, "Receipt", "110");
    }

    @Test void nativeStringsRoundTripUtf8() {
        // JEP 454. The allocated string includes a terminating zero byte.
        try (var arena = Arena.ofConfined()) {
            var text = arena.allocateFrom("€");
            assertEquals(4, text.byteSize());
            assertEquals("€", text.getString(0));
            assertEquals(0, text.get(ValueLayout.JAVA_BYTE, 3));
        }
    }

    record Entry(String key, int value) {}

    @Test void unnamedComponentsAndCatchParametersCanRepeat() {
        // JEP 456. Only the key is needed.
        Object input = new Entry("abc", 12);
        if (input instanceof Entry(var key, _)) {
            try {
                Integer.parseInt(key);
                fail("Expected a non-numeric key");
            } catch (NumberFormatException _) {
                assertEquals("abc", key);
            }
        } else fail("Expected an entry");
    }

    @Test void inspectRecordAccessorsWithoutLoadingAnotherClass() throws Exception {
        // JEP 457. Parse compiled bytes with the final Java 24 API.
        try (var bytes = getClass().getResourceAsStream("Java22Test$Entry.class")) {
            var model = ClassFile.of().parse(bytes.readAllBytes());
            var names = model.methods().stream().map(m -> m.methodName().stringValue()).toList();
            assertTrue(names.containsAll(List.of("key", "value")));
        }
    }

    @Test void fixedWindowsKeepTheLastPartialBatch() {
        // JEP 461
        var batches = Stream.of(1, 2, 3, 4, 5).gather(Gatherers.windowFixed(2)).toList();
        assertEquals(List.of(List.of(1, 2), List.of(3, 4), List.of(5)), batches);
    }

    static class Label extends ArrayList<String> {
        Label(int size) {
            // JEP 447
            if (size < 1) throw new IllegalArgumentException();
            super(size);
        }
    }

    @Test void validateSizeBeforeCallingSuper() {
        assertThrows(IllegalArgumentException.class, () -> new Label(0));
        assertTrue(new Label(1).isEmpty());
    }

    @Test void scopedBindingSurvivesChildFailure() {
        // JEPs 462 and 464
        var key = ScopedValue.<String>newInstance();
        ScopedValue.where(key, "customer").run(() -> {
            try (var scope = StructuredTaskScope.open()) {
                scope.fork(() -> { throw new IllegalStateException(key.get()); });
                var error = assertThrows(StructuredTaskScope.FailedException.class, scope::join);
                assertEquals("customer", error.getCause().getMessage());
            }
            assertEquals("customer", key.get());
        });
        assertFalse(key.isBound());
    }
}
