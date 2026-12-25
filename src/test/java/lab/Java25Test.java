package lab;

import module java.base;
import jdk.jfr.FlightRecorder;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java25Test {
    @Test void stableValuesInitializeOnceOnDemand() {
        // JEP 502 preview. A second initializer is never invoked.
        StableValue<String> greeting = StableValue.of();
        assertFalse(greeting.isSet());
        assertEquals("hello", greeting.orElseSet(() -> "hello"));
        assertEquals("hello", greeting.orElseSet(() -> fail("Already initialized")));
        assertFalse(greeting.trySet("replacement"));
    }

    @Test void keyDerivationMatchesThePublishedExample() throws Exception {
        // JEP 510. RFC 5869 appendix A.1 uses fixed test inputs.
        var hex = HexFormat.of();
        var parameters = HKDFParameterSpec.ofExtract()
                .addIKM(hex.parseHex("0b".repeat(22)))
                .addSalt(hex.parseHex("000102030405060708090a0b0c"))
                .thenExpand(hex.parseHex("f0f1f2f3f4f5f6f7f8f9"), 42);
        var bytes = KDF.getInstance("HKDF-SHA256").deriveData(parameters);
        assertEquals("3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf"
                + "34007208d5b887185865", hex.formatHex(bytes));
    }

    @Test void moduleImportIncludesExportedPackages() {
        // JEP 511. One import supplies LocalDate, List and DateTimeFormatter.
        assertEquals(List.of("2025-09-16"), List.of(LocalDate.of(2025, 9, 16)).stream()
                .map(DateTimeFormatter.ISO_LOCAL_DATE::format).toList());
    }

    static class Product {
        final String label;
        Product(String label) { this.label = label; }
    }

    static class Pack extends Product {
        Pack(int count) {
            // JEP 513. Validate and compute arguments before calling super.
            if (count < 1) throw new IllegalArgumentException("Empty pack");
            String label = count + " items";
            super(label);
        }
    }

    @Test void constructorsCanValidateBeforeSuper() {
        assertEquals("3 items", new Pack(3).label);
        assertThrows(IllegalArgumentException.class, () -> new Pack(0));
    }

    static final ScopedValue<String> USER = ScopedValue.newInstance();

    @Test void scopedValuesRestoreOuterBindings() {
        // JEP 446 preview in 21, JEP 506 final in 25.
        ScopedValue.where(USER, "guest").run(() -> {
            ScopedValue.where(USER, "admin").run(() -> assertEquals("admin", USER.get()));
            assertEquals("guest", USER.get());
        });
        assertFalse(USER.isBound());
    }

    @Test void childTasksInheritTheScopedValue() throws Exception {
        // JEPs 453 and 505. Open the scope inside the binding, then join before reading.
        var result = ScopedValue.where(USER, "Ada").call(() -> {
            try (var scope = StructuredTaskScope.open()) {
                var greeting = scope.fork(() -> "Hello ");
                var name = scope.fork(USER::get);
                scope.join();
                return greeting.get() + name.get();
            }
        });
        assertEquals("Hello Ada", result);
    }

    @Test void failedChildFailsTheJoin() {
        try (var scope = StructuredTaskScope.open()) {
            scope.fork(() -> { throw new IllegalStateException("Unavailable"); });
            var error = assertThrows(StructuredTaskScope.FailedException.class, scope::join);
            assertInstanceOf(IllegalStateException.class, error.getCause());
        }
    }

    // JEP 507 preview. Narrowing succeeds only if the value fits exactly.
    String classify(int value) {
        return switch (value) {
            case byte b -> "byte " + b;
            case int i -> "int " + i;
        };
    }

    @Test void primitivePatternsCheckRepresentability() {
        assertEquals("byte 127", classify(127));
        assertEquals("int 128", classify(128));
        double fraction = 1.5;
        assertFalse(fraction instanceof int);
    }

    @Test void pemRoundTripsAPublicKey() throws Exception {
        // JEP 470 preview. The PEM text includes a type label.
        var key = KeyPairGenerator.getInstance("Ed25519").generateKeyPair().getPublic();
        var text = PEMEncoder.of().encodeToString(key);
        assertTrue(text.startsWith("-----BEGIN PUBLIC KEY-----"));
        assertEquals(key, PEMDecoder.of().decode(text, PublicKey.class));
    }

    @Test void flightRecorderExposesNewEventTypes() {
        // JEPs 509 and 520. Registration is independent of sampling support.
        var events = FlightRecorder.getFlightRecorder().getEventTypes().stream()
                .map(type -> type.getName()).toList();
        assertTrue(events.containsAll(List.of("jdk.CPUTimeSample", "jdk.MethodTiming", "jdk.MethodTrace")));
    }
}
