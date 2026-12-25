package lab;

import module java.base;
import java.security.Signature; // java.base also exports java.lang.classfile.Signature
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Java24Test {
    @Test void legacyMemoryAccessCanBeDenied() throws Exception {
        // JEP 498. Opt into denial instead of the default warning.
        LauncherTest.launch(25, "LegacyAccess", "legacy access denied", "--sun-misc-unsafe-memory-access=deny");
    }

    @Test void nativeAccessCanBeDeniedBeforeLoadingALibrary() throws Exception {
        // JEP 472. Run in a child JVM to isolate its native-access policy.
        LauncherTest.launch(25, "Restrictions", "native access denied", "--illegal-native-access=deny");
    }

    @Test void scanEmitsEveryRunningBalanceWhileFoldEmitsOnlyTheLast() {
        // JEP 485. Both gatherers start at zero.
        var amounts = List.of(10, -3, 5);
        var balances = amounts.stream().gather(Gatherers.scan(() -> 0, Integer::sum)).toList();
        var closing = amounts.stream().gather(Gatherers.fold(() -> 0, Integer::sum)).toList();
        assertEquals(List.of(10, 7, 12), balances);
        assertEquals(List.of(12), closing);
    }

    @Test void classFileApiBuildsAndVerifiesAnEmptyClass() {
        // JEP 484. Build in memory without invoking javac.
        var api = ClassFile.of();
        var name = ClassDesc.of("lab.Generated");
        byte[] bytes = api.build(name, builder -> builder.withFlags(ClassFile.ACC_PUBLIC));
        assertTrue(api.verify(bytes).isEmpty());
        assertEquals(name, api.parse(bytes).thisClass().asSymbol());
    }

    @Test void aMonitorNoLongerPinsTheOnlyCarrier() throws Exception {
        // JEP 491. Run separately so scheduler settings cannot affect other tests.
        LauncherTest.launch(25, "Monitor", "true", "-Djdk.virtualThreadScheduler.parallelism=1",
                "-Djdk.virtualThreadScheduler.maxPoolSize=1");
    }

    @Test void firstSuccessfulChildWinsEvenIfAnotherFails() throws Exception {
        // JEPs 487 and 499 using the Java 25 joiner API.
        var tenant = ScopedValue.<String>newInstance();
        var answer = ScopedValue.where(tenant, "shop").call(() -> {
            var joiner = StructuredTaskScope.Joiner.<String>anySuccessfulResultOrThrow();
            try (var scope = StructuredTaskScope.open(joiner)) {
                scope.fork(() -> { throw new IOException("primary unavailable"); });
                scope.fork(() -> tenant.get() + " backup");
                return scope.join();
            }
        });
        assertEquals("shop backup", answer);
    }

    @Test void primitiveSwitchAcceptsLongSelectors() {
        // JEP 488
        long count = 3_000_000_000L;
        String size = switch (count) {
            case int i -> "int";
            case long l -> "long";
        };
        assertEquals("long", size);
    }

    @SuppressWarnings("removal")
    @Test void securityManagerCannotBeInstalled() {
        // JEP 486. Even clearing it is unsupported.
        assertThrows(UnsupportedOperationException.class, () -> System.setSecurityManager(null));
    }

    @Test void deriveSeparateKeysForTwoContexts() throws Exception {
        // JEP 478, finalized in 25. Only the context label changes.
        var input = new byte[32];
        new SecureRandom().nextBytes(input);
        var kdf = KDF.getInstance("HKDF-SHA256");
        var read = HKDFParameterSpec.ofExtract().addIKM(input).thenExpand(new byte[]{1}, 16);
        var write = HKDFParameterSpec.ofExtract().addIKM(input).thenExpand(new byte[]{2}, 16);
        assertFalse(Arrays.equals(kdf.deriveData(read), kdf.deriveData(write)));
    }

    @Test void mlKemEncapsulatesASharedSecret() throws Exception {
        // JEP 496. Exchange only the encapsulation with the private-key holder.
        var pair = KeyPairGenerator.getInstance("ML-KEM-768").generateKeyPair();
        var kem = KEM.getInstance("ML-KEM");
        var sent = kem.newEncapsulator(pair.getPublic()).encapsulate();
        var received = kem.newDecapsulator(pair.getPrivate()).decapsulate(sent.encapsulation());
        assertArrayEquals(sent.key().getEncoded(), received.getEncoded());
    }

    @Test void mlDsaVerifiesASignedMessage() throws Exception {
        // JEP 497
        var pair = KeyPairGenerator.getInstance("ML-DSA-65").generateKeyPair();
        var message = "delivery confirmed".getBytes(StandardCharsets.UTF_8);
        var signature = Signature.getInstance("ML-DSA");
        signature.initSign(pair.getPrivate());
        signature.update(message);
        byte[] signed = signature.sign();
        signature.initVerify(pair.getPublic());
        signature.update(message);
        assertTrue(signature.verify(signed));
    }
}
