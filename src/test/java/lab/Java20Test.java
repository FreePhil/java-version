package lab;

import java.lang.foreign.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java20Test {
    @Test void historicalForLoopCanDestructureRecords() throws Exception {
        LauncherTest.launch(20, "Loop20", "10"); // JEP 432, removed in 21
    }

    record Box<T>(T value) {}

    @Test void genericRecordPatternInfersTheComponentType() {
        // JEPs 432 and 433. No cast is needed to call a String method.
        Box<String> input = new Box<>(" tea ");
        String result = switch (input) {
            case Box(var text) when !text.isBlank() -> text.strip();
            default -> "empty";
        };
        assertEquals("tea", result);
    }

    @Test void structuredChildrenInheritBindingsButIndependentThreadsDoNot() throws Exception {
        // JEPs 429, 436 and 437 in their Java 25 forms.
        var request = ScopedValue.<String>newInstance();
        ScopedValue.where(request, "R1").call(() -> {
            try (var pool = Executors.newVirtualThreadPerTaskExecutor();
                 var scope = StructuredTaskScope.open()) {
                var independent = pool.submit(request::isBound);
                var child = scope.fork(request::get);
                scope.join();
                assertFalse(independent.get());
                assertEquals("R1", child.get());
            }
            return null;
        });
        assertFalse(request.isBound());
    }

    @Test void confinedMemoryRejectsAccessFromAnotherThread() throws Exception {
        // JEP 434. The owning thread can still use the segment after the failed read.
        try (var arena = Arena.ofConfined(); var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var segment = arena.allocate(ValueLayout.JAVA_INT);
            var read = pool.submit(() -> segment.get(ValueLayout.JAVA_INT, 0));
            var failure = assertThrows(ExecutionException.class, read::get);
            assertInstanceOf(WrongThreadException.class, failure.getCause());
            assertEquals(0, segment.get(ValueLayout.JAVA_INT, 0));
        }
    }
}
