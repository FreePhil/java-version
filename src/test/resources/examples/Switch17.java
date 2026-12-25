class Switch17 {
    public static void main(String[] args) {
        Object value = "Ada";
        String result = switch (value) {
            case String s && !s.isEmpty() -> s.toUpperCase();
            default -> "empty";
        };
        System.out.println(result);
    }
}
