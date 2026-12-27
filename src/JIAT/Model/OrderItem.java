package JIAT.Model;

public record OrderItem(String name, int price, int quantity) {

    public long total() {
        return (long) price * quantity;
    }
}
