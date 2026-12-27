package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Model.Cart;
import JIAT.Model.Money;
import JIAT.Model.Order;
import JIAT.Model.OrderItem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class OrderDao {

    private static final String SELECT = "SELECT o.*, c.CustomerName FROM orderdetails o"
            + " JOIN customer c ON c.CustomerID = o.CustomerID";

    private OrderDao() {
    }

    /**
     * Saves a sale: takes the stock, writes the bill and its items. If any
     * product has run out, nothing at all is saved.
     */
    public static Order checkout(List<Cart.Line> lines, int customerId, String payment, Integer cash, String cashier)
            throws UserMessage {
        if (lines.isEmpty()) {
            throw new UserMessage("Add a product before completing the sale.");
        }
        long total = lines.stream().mapToLong(Cart.Line::total).sum();
        if (total > Integer.MAX_VALUE) {
            throw new UserMessage("The total is too large for one bill.");
        }
        if (Order.CASH.equals(payment) && (cash == null || cash < total)) {
            throw new UserMessage("The cash received is less than " + Money.rupees(total) + ".");
        }
        LocalDateTime now = LocalDateTime.now().withNano(0);
        // The same order on every till, so two sales can never wait on each other.
        List<Cart.Line> ordered = lines.stream().sorted(Comparator.comparingInt((Cart.Line l) -> l.product().id())).toList();
        int pk = Sql.transaction(con -> {
            for (Cart.Line line : ordered) {
                int taken = Sql.update(con, "UPDATE product SET Quantity = Quantity - ? WHERE ProductID = ? AND Quantity >= ?",
                        line.quantity(), line.product().id(), line.quantity());
                if (taken == 0) {
                    throw new UserMessage("There isn't enough " + line.product().name() + " left. Nothing was saved.");
                }
            }
            String temporary = UUID.randomUUID().toString();
            Sql.update(con, "INSERT INTO orderdetails (OrderID, CustomerID, OrderDate, TatalPaid, CreatedAt,"
                    + " PaymentMethod, CashReceived, CashierName, Status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    temporary, customerId, now.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), (int) total,
                    now.format(Sql.TIME), payment, Order.CASH.equals(payment) ? cash : null, cashier, Order.COMPLETED);
            int id = Sql.list(con, "SELECT Order_Pk FROM orderdetails WHERE OrderID = ?", rs -> rs.getInt(1), temporary).get(0);
            Sql.update(con, "UPDATE orderdetails SET OrderID = ? WHERE Order_Pk = ?", String.format("Bill-%08d", id), id);
            for (Cart.Line line : lines) {
                Sql.update(con, "INSERT INTO order_item (Order_Pk, ProductID, ProductName, Price, Quantity)"
                        + " VALUES (?, ?, ?, ?, ?)", id, line.product().id(), line.product().name(),
                        line.product().price(), line.quantity());
            }
            return id;
        });
        return byId(pk);
    }

    /** Puts the stock back and takes the bill out of the sales figures. */
    public static void cancel(int pk) throws UserMessage {
        Sql.transaction(con -> {
            int changed = Sql.update(con, "UPDATE orderdetails SET Status = ? WHERE Order_Pk = ? AND Status <> ?",
                    Order.CANCELLED, pk, Order.CANCELLED);
            if (changed == 0) {
                throw new UserMessage("This bill was already cancelled.");
            }
            return Sql.update(con, "UPDATE product p JOIN (SELECT ProductID, SUM(Quantity) AS sold FROM order_item"
                    + " WHERE Order_Pk = ? AND ProductID IS NOT NULL GROUP BY ProductID) i ON i.ProductID = p.ProductID"
                    + " SET p.Quantity = p.Quantity + i.sold", pk);
        });
    }

    public static Order byId(int pk) throws UserMessage {
        List<Order> found = Sql.list(SELECT + " WHERE o.Order_Pk = ?", OrderDao::read, pk);
        if (found.isEmpty()) {
            throw new UserMessage("That bill was not found.");
        }
        return found.get(0);
    }

    /** Newest first. A null date means all bills. */
    public static List<Order> since(LocalDate from) throws UserMessage {
        String order = " ORDER BY o.CreatedAt DESC, o.Order_Pk DESC";
        return from == null ? Sql.list(SELECT + order, OrderDao::read)
                : Sql.list(SELECT + " WHERE o.CreatedAt >= ?" + order, OrderDao::read, from + " 00:00:00");
    }

    /** Empty for bills made before version 2, which did not record their items. */
    public static List<OrderItem> items(int pk) throws UserMessage {
        return Sql.list("SELECT ProductName, Price, Quantity FROM order_item WHERE Order_Pk = ? ORDER BY ItemID",
                rs -> new OrderItem(rs.getString(1), rs.getInt(2), rs.getInt(3)), pk);
    }

    private static Order read(ResultSet rs) throws SQLException {
        int cash = rs.getInt("CashReceived");
        Integer cashOrNull = rs.wasNull() ? null : cash;
        return new Order(rs.getInt("Order_Pk"), rs.getString("OrderID"), rs.getInt("CustomerID"),
                rs.getString("CustomerName"), Sql.time(rs, "CreatedAt"), rs.getInt("TatalPaid"),
                rs.getString("PaymentMethod"), cashOrNull, rs.getString("CashierName"), rs.getString("Status"));
    }
}
