package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Model.Category;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class CategoryDao {

    private CategoryDao() {
    }

    public static List<Category> all() throws UserMessage {
        return Sql.list("SELECT c.CategoryID, c.CategoryName, COUNT(p.ProductID) AS products FROM category c"
                + " LEFT JOIN product p ON p.CategoryFK = c.CategoryID"
                + " GROUP BY c.CategoryID, c.CategoryName ORDER BY c.CategoryName",
                rs -> new Category(rs.getInt(1), rs.getString(2), rs.getInt(3)));
    }

    public static void add(String name) throws UserMessage {
        Sql.transaction(con -> {
            checkName(con, name, 0);
            return Sql.update(con, "INSERT INTO category (CategoryName) VALUES (?)", name);
        });
    }

    public static void rename(int id, String name) throws UserMessage {
        Sql.transaction(con -> {
            checkName(con, name, id);
            return Sql.update(con, "UPDATE category SET CategoryName = ? WHERE CategoryID = ?", name, id);
        });
    }

    public static void delete(int id) throws UserMessage {
        Sql.transaction(con -> {
            int products = Sql.list(con, "SELECT COUNT(*) FROM product WHERE CategoryFK = ?", rs -> rs.getInt(1), id).get(0);
            if (products > 0) {
                throw new UserMessage("This category still has " + products + (products == 1 ? " product" : " products")
                        + ". Move or delete them first.");
            }
            return Sql.update(con, "DELETE FROM category WHERE CategoryID = ?", id);
        });
    }

    private static void checkName(Connection con, String name, int exceptId) throws SQLException, UserMessage {
        if (!Sql.list(con, "SELECT 1 FROM category WHERE CategoryName = ? AND CategoryID <> ?",
                rs -> 1, name, exceptId).isEmpty()) {
            throw new UserMessage("There is already a category called " + name + ".");
        }
    }
}
