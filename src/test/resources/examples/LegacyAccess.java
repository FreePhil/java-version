import sun.misc.Unsafe;

class LegacyAccess {
    public static void main(String[] args) throws Exception {
        var field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var unsafe = (Unsafe) field.get(null);
        try {
            // Query array metadata only. No raw memory reads or writes.
            unsafe.arrayBaseOffset(byte[].class);
            throw new AssertionError("Expected denial");
        } catch (UnsupportedOperationException expected) {
            System.out.println("legacy access denied");
        }
    }
}
