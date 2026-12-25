package lab;

import java.lang.foreign.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.KEM;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java21Test {
    record Point(int x, int y) {}
    record Line(Point start, Point end) {}

    // JEPs 406, 440 and 441. Order matters because the first matching case wins.
    String describe(Object value) {
        return switch (value) {
            case null -> "missing";
            case Line(Point(var x1, var y1), Point(var x2, var y2)) when y1 == y2 ->
                "horizontal length " + Math.abs(x2 - x1);
            case Line line -> "other line";
            case String s -> s.strip();
            default -> "unknown";
        };
    }

    @Test void guardedPatternsDestructureNestedRecords() {
        assertEquals("horizontal length 3", describe(new Line(new Point(5, 1), new Point(2, 1))));
        assertEquals("other line", describe(new Line(new Point(0, 0), new Point(1, 2))));
        assertEquals("missing", describe(null));
        assertEquals("hello", describe(" hello "));
        assertEquals("unknown", describe(42));
    }

    @Test void reversedCollectionsAreLiveViews() {
        // JEP 431. A mutation at the front of the view changes the original tail.
        SequencedCollection<Integer> numbers = new ArrayList<>(List.of(1, 2));
        numbers.reversed().addFirst(3);
        assertEquals(3, numbers.getLast());
        SequencedSet<String> names = new LinkedHashSet<>(List.of("A", "B"));
        names.addFirst("B");
        assertEquals("B", names.getFirst());
        SequencedMap<String, Integer> scores = new LinkedHashMap<>();
        scores.put("A", 1);
        scores.putFirst("B", 2);
        assertEquals("A", scores.pollLastEntry().getKey());
    }

    @Test void executorCreatesAVirtualThreadPerTask() throws Exception {
        // JEP 444. Closing the executor waits for outstanding work.
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = pool.submit(Thread::currentThread);
            var second = pool.submit(Thread::currentThread);
            assertTrue(first.get().isVirtual());
            assertNotSame(first.get(), second.get());
        }
    }

    @Test void unnamedPatternsAndVariablesDiscardUnusedValues() {
        // JEP 443 preview in 21, final in 22.
        Object input = new Line(new Point(4, 5), new Point(7, 8));
        if (input instanceof Line(Point(int x, _), _)) assertEquals(4, x);
        else fail("Expected a line");
        try {
            Integer.parseInt("oops");
            fail("Expected invalid input");
        } catch (NumberFormatException _) {
            // Only the exception type matters.
        }
    }

    @Test void closingAnArenaInvalidatesItsNativeMemory() {
        // JEPs 412 and 442 evolved into the final Java 22 API.
        MemorySegment segment;
        try (var arena = Arena.ofConfined()) {
            segment = arena.allocate(ValueLayout.JAVA_INT);
            segment.set(ValueLayout.JAVA_INT, 0, 42);
            assertEquals(42, segment.get(ValueLayout.JAVA_INT, 0));
        }
        assertThrows(IllegalStateException.class, () -> segment.get(ValueLayout.JAVA_INT, 0));
    }

    @Test void keyEncapsulationProducesMatchingSecrets() throws Exception {
        // JEP 452. Only the encapsulation travels from sender to receiver.
        var receiver = KeyPairGenerator.getInstance("X25519").generateKeyPair();
        var kem = KEM.getInstance("DHKEM");
        var sent = kem.newEncapsulator(receiver.getPublic()).encapsulate();
        var received = kem.newDecapsulator(receiver.getPrivate()).decapsulate(sent.encapsulation());
        assertArrayEquals(sent.key().getEncoded(), received.getEncoded());
    }

    @Test void stringsSupportBoundedSearchAndRepetition() {
        assertEquals(-1, "abcabc".indexOf("bc", 2, 4));
        assertEquals("abab", new StringBuilder().repeat("ab", 2).toString());
    }
}
