package lab;

import java.lang.foreign.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java19Test {
    record Order(String item, int count) {}

    @Test void recordPatternsBindComponentsInSwitch() {
        // JEPs 405 and 427. The guard can refer to both extracted components.
        Object input = new Order("tea", 3);
        var label = switch (input) {
            case Order(String item, int count) when count > 1 -> count + " x " + item;
            case Order order -> order.item();
            default -> "unknown";
        };
        assertEquals("3 x tea", label);
    }

    @Test void virtualThreadBuilderAssignsSequentialNames() throws Exception {
        // JEP 425. Building a thread and starting it are separate operations.
        var factory = Thread.ofVirtual().name("worker-", 1).factory();
        var thread = factory.newThread(() -> {});
        assertTrue(thread.isVirtual());
        assertEquals(Thread.State.NEW, thread.getState());
        assertEquals("worker-1", thread.getName());
        assertEquals("worker-2", factory.newThread(() -> {}).getName());
        thread.start();
        thread.join();
    }

    @Test void structuredTasksReturnResultsInForkOrder() throws Exception {
        // JEP 428, using the Java 25 joiner API.
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.<String>allSuccessfulOrThrow())) {
            scope.fork(() -> "tea");
            scope.fork(() -> "cake");
            assertEquals(List.of("tea", "cake"), scope.join().map(task -> task.get()).toList());
        }
    }

    @Test void aSliceSharesStorageWithItsParent() {
        // JEP 424. Slice offsets are bytes, even when the array contains integers.
        int[] values = {10, 20};
        var second = MemorySegment.ofArray(values).asSlice(Integer.BYTES);
        second.set(ValueLayout.JAVA_INT, 0, 99);
        assertArrayEquals(new int[]{10, 99}, values);
    }

    @Test void futureStateDistinguishesFailureFromSuccess() {
        var success = CompletableFuture.completedFuture(42);
        assertEquals(Future.State.SUCCESS, success.state());
        assertEquals(42, success.resultNow());
        var failure = CompletableFuture.failedFuture(new IllegalArgumentException());
        assertEquals(Future.State.FAILED, failure.state());
        assertInstanceOf(IllegalArgumentException.class, failure.exceptionNow());
        assertThrows(IllegalStateException.class, failure::resultNow);
    }
}
