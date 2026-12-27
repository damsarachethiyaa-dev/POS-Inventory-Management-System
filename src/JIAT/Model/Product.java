package JIAT.Model;

public record Product(int id, String name, int quantity, int price, String description,
        int categoryId, String categoryName, int lowStockAt) {

    public boolean isLow() {
        return quantity < lowStockAt;
    }
}
