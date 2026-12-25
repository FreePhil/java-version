class Restrictions {
    public static void main(String[] args) throws Exception {
        try {
            System.loadLibrary("lesson_missing_library");
            throw new AssertionError();
        } catch (IllegalCallerException expected) {
            System.out.println("native access denied");
        }
    }
}
