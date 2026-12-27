package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Model.Customer;
import java.util.List;

public final class CustomerDao {

    private CustomerDao() {
    }

    public static List<Customer> all() throws UserMessage {
        return Sql.list("SELECT c.CustomerID, c.CustomerName, c.MobileNumber, c.Email,"
                + " COUNT(o.Order_Pk) AS bills, COALESCE(SUM(o.TatalPaid), 0) AS spent FROM customer c"
                + " LEFT JOIN orderdetails o ON o.CustomerID = c.CustomerID AND o.Status <> 'Cancelled'"
                + " GROUP BY c.CustomerID, c.CustomerName, c.MobileNumber, c.Email ORDER BY c.CustomerID",
                rs -> new Customer(rs.getInt("CustomerID"), rs.getString("CustomerName"), Sql.text(rs, "MobileNumber"),
                        Sql.text(rs, "Email"), rs.getInt("bills"), rs.getLong("spent")));
    }

    /** Returns the new customer's number. */
    public static int add(String name, String mobile, String email) throws UserMessage {
        return Sql.transaction(con -> {
            Sql.update(con, "INSERT INTO customer (CustomerName, MobileNumber, Email) VALUES (?, ?, ?)", name, mobile, email);
            return Sql.list(con, "SELECT LAST_INSERT_ID()", rs -> rs.getInt(1)).get(0);
        });
    }

    public static void update(int id, String name, String mobile, String email) throws UserMessage {
        Sql.update("UPDATE customer SET CustomerName = ?, MobileNumber = ?, Email = ? WHERE CustomerID = ?",
                name, mobile, email, id);
    }

    public static void delete(int id) throws UserMessage {
        Sql.transaction(con -> {
            int bills = Sql.list(con, "SELECT COUNT(*) FROM orderdetails WHERE CustomerID = ?", rs -> rs.getInt(1), id).get(0);
            if (bills > 0) {
                throw new UserMessage("This customer has " + bills + (bills == 1 ? " bill" : " bills")
                        + ", so they can't be deleted.");
            }
            int others = Sql.list(con, "SELECT COUNT(*) FROM customer WHERE CustomerID <> ?", rs -> rs.getInt(1), id).get(0);
            if (others == 0) {
                throw new UserMessage("Every sale needs a customer, so the last one can't be deleted.");
            }
            return Sql.update(con, "DELETE FROM customer WHERE CustomerID = ?", id);
        });
    }
}
