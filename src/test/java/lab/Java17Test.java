package lab;

import java.io.*;
import java.time.Instant;
import java.util.HexFormat;
import java.util.random.RandomGeneratorFactory;
import jdk.incubator.vector.IntVector;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java17Test {
    // JEP 409. The compiler rejects any third direct implementation.
    sealed interface Payment permits Cash, Card, Bitcoin {}
    record Cash(int amount) implements Payment {}
    record Card(String lastFour) implements Payment {}

    record Bitcoin(double amount) implements Payment {} // This line will cause a compilation error because Bitcoin is not permitted.

    @Test void sealedTypesDescribeAClosedSet() {
        assertTrue(Payment.class.isSealed());
        assertArrayEquals(new Class<?>[]{Cash.class, Card.class}, Payment.class.getPermittedSubclasses());
    }

    @Test void sameSeedReplaysTheSameSimulation() {
        // JEP 356. Choose an algorithm by name without coupling to its implementation.
        var factory = RandomGeneratorFactory.of("L64X128MixRandom");
        assertArrayEquals(factory.create(42).ints(8).toArray(), factory.create(42).ints(8).toArray());
    }

    @Test void overflowOccursBeforeDivision() {
        // JEP 306. All expressions have strict floating-point semantics.
        double max = Double.MAX_VALUE;
        assertEquals(Double.POSITIVE_INFINITY, max * 2 / 2);
        assertEquals(max, max / 2 * 2);

        var nanA = Double.NaN;
        var nanB = Double.NaN;
        assertFalse(Double.NaN == Double.NaN);
        assertTrue(Double.isNaN(Double.NaN));
        assertEquals(nanA, nanB);
    }

    @Test void moduleBoundariesProtectPrivateFields() throws Exception {
        // JEP 403. No --add-opens for java.lang in this project.
        assertFalse(String.class.getDeclaredField("value").trySetAccessible());
    }

    @Test void filterFactoryCanSelectAFilterForThisStream() throws Exception {
        // JEP 415. Inspect the factory without replacing JVM-wide policy.
        var reject = ObjectInputFilter.Config.createFilter("!java.time.**;*");
        var selected = ObjectInputFilter.Config.getSerialFilterFactory().apply(null, reject);
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(Instant.EPOCH);
        }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            in.setObjectInputFilter(selected);
            assertThrows(InvalidClassException.class, in::readObject);
        }
    }

    @Test void vectorAdditionOperatesOnFourLanes() {
        // JEPs 414, 448, 508. The API is still incubating in 25.
        var prices = IntVector.fromArray(IntVector.SPECIES_128, new int[]{2, 4, 6, 8}, 0);
        assertArrayEquals(new int[]{3, 5, 7, 9}, prices.add(1).toArray());
    }

    @Test void hexFormatRoundTripsBytesWithDelimiters() {
        var hex = HexFormat.ofDelimiter(":").withUpperCase();
        byte[] bytes = {0, 15, -1};
        assertEquals("00:0F:FF", hex.formatHex(bytes));
        assertArrayEquals(bytes, hex.parseHex("00:0F:FF"));
    }
}
