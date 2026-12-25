package lab;

import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorOperators;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VectorTest {
    // JEPs 417, 426, 438, 460, 469 and 489 continued incubation.
    // These examples use the Java 25 revision throughout.
    @Test void aMaskSelectsOnlyNegativeLanes() {
        var values = IntVector.fromArray(IntVector.SPECIES_128, new int[]{-3, 0, 4, -1}, 0);
        var negative = values.lt(0);
        assertEquals(2, negative.trueCount());
        assertArrayEquals(new int[]{0, 0, 4, 0}, values.blend(0, negative).toArray());
    }

    @Test void maskedLoadsHandleAnIncompleteLastVector() {
        int[] data = {1, 2, 3, 4, 5};
        var species = IntVector.SPECIES_128;
        int sum = 0;
        for (int i = 0; i < data.length; i += species.length()) {
            var mask = species.indexInRange(i, data.length);
            var lanes = IntVector.fromArray(species, data, i, mask);
            sum += lanes.reduceLanes(VectorOperators.ADD);
        }
        assertEquals(15, sum);
    }
}
