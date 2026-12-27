package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Model.Product;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class ProductDao {

    private static final String SELECT = "SELECT p.*, c.CategoryName FROM product p"
            + " JOIN category c ON c.CategoryID = p.CategoryFK";

    private ProductDao() {
    }

    public static List<Product> all() throws UserMessage {
        return Sql.list(SELECT + " ORDER BY p.ProductID", ProductDao::read);
    }

    public static List<Product> low() throws UserMessage {
        return Sql.list(SELECT + " WHERE p.Quantity < p.LowStockAt ORDER BY p.Quantity, p.ProductName", ProductDao::read);
    }

    /** Best sellers first, then the products with most stock, so there is always something to show. */
    public static List<Product> popular(int howMany) throws UserMessage {
        return Sql.list(SELECT + " LEFT JOIN (SELECT ProductID, SUM(Quantity) AS sold FROM order_item GROUP BY ProductID) s"
                + " ON s.ProductID = p.ProductID WHERE p.Quantity > 0"
                + " ORDER BY COALESCE(s.sold, 0) DESC, p.Quantity DESC, p.ProductID LIMIT ?", ProductDao::read, howMany);
    }

    public static void add(String name, int quantity, int price, String description, int categoryId, int lowStockAt)
            throws UserMessage {
        Sql.update("INSERT INTO product (ProductName, Quantity, Price, Description, CategoryFK, LowStockAt)"
                + " VALUES (?, ?, ?, ?, ?, ?)", name, quantity, price, description, categoryId, lowStockAt);
    }

    /**
     * Saves the details and moves stock by the given amount, up for a delivery
     * or down for damaged goods. Moving by an amount, not setting a total,
     * keeps sales made at the same moment on another till.
     */
    public static void update(int id, String name, int stockChange, int price, String description, int categoryId,
            int lowStockAt) throws UserMessage {
        Sql.transaction(con -> {
            List<Integer> stock = Sql.list(con, "SELECT Quantity FROM product WHERE ProductID = ? FOR UPDATE",
                    rs -> rs.getInt(1), id);
            if (stock.isEmpty()) {
                throw new UserMessage("This product was deleted by someone else.");
            }
            long result = (long) stock.get(0) + stockChange;
            if (result < 0) {
                throw new UserMessage("Only " + stock.get(0) + " in stock, so " + -stockChange + " can't be taken out.");
            }
            if (result > Integer.MAX_VALUE) {
                throw new UserMessage("That is more stock than the app can count.");
            }
            return Sql.update(con, "UPDATE product SET ProductName = ?, Quantity = ?, Price = ?, Description = ?,"
                    + " CategoryFK = ?, LowStockAt = ? WHERE ProductID = ?",
                    name, (int) result, price, description, categoryId, lowStockAt, id);
        });
    }

    /** Old bills keep their own copy of the name and price, so they are not affected. */
    public static void delete(int id) throws UserMessage {
        Sql.update("DELETE FROM product WHERE ProductID = ?", id);
    }

    private static Product read(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("ProductID"), rs.getString("ProductName"), rs.getInt("Quantity"),
                rs.getInt("Price"), Sql.text(rs, "Description"), rs.getInt("CategoryFK"),
                rs.getString("CategoryName"), rs.getInt("LowStockAt"));
    }
}
