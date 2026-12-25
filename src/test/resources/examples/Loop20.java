import java.util.List;

class Loop20 {
    record Item(int price, int count) {}

    public static void main(String[] args) {
        int total = 0;
        for (Item(int price, int count) : List.of(new Item(3, 2), new Item(4, 1))) {
            total += price * count;
        }
        System.out.println(total);
    }
}
