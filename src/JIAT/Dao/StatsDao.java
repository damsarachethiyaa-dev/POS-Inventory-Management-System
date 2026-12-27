package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Model.Order;
import JIAT.Model.Product;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Everything the dashboard shows. Cancelled bills are never counted. */
public final class StatsDao {

    public record Day(LocalDate date, long sales, int bills) {
    }

    public record Seller(String name, long quantity, long sales) {
    }

    /** Days run from oldest to today, with zeros for days without sales. */
    public record Dashboard(List<Day> days, List<Seller> bestSellers, List<Product> lowStock) {

        public Day today() {
            return days.get(days.size() - 1);
        }

        public Day yesterday() {
            return days.get(days.size() - 2);
        }

        public long sales() {
            return days.stream().mapToLong(Day::sales).sum();
        }
    }

    private StatsDao() {
    }

    public static Dashboard dashboard(LocalDate today, int numberOfDays) throws UserMessage {
        LocalDate first = today.minusDays(numberOfDays - 1L);
        String from = first + " 00:00:00";
        String until = today.plusDays(1) + " 00:00:00";
        Map<String, Day> byDate = new HashMap<>();
        Sql.list("SELECT DATE_FORMAT(CreatedAt, '%Y-%m-%d') AS d, SUM(TatalPaid), COUNT(*) FROM orderdetails"
                + " WHERE CreatedAt >= ? AND CreatedAt < ? AND Status <> ? GROUP BY d",
                rs -> byDate.put(rs.getString(1), new Day(LocalDate.parse(rs.getString(1)), rs.getLong(2), rs.getInt(3))),
                from, until, Order.CANCELLED);
        List<Day> days = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
            days.add(byDate.getOrDefault(d.toString(), new Day(d, 0, 0)));
        }
        List<Seller> best = Sql.list("SELECT i.ProductName, SUM(i.Quantity) AS sold, SUM(i.Quantity * i.Price)"
                + " FROM order_item i JOIN orderdetails o ON o.Order_Pk = i.Order_Pk"
                + " WHERE o.CreatedAt >= ? AND o.CreatedAt < ? AND o.Status <> ?"
                + " GROUP BY i.ProductName ORDER BY sold DESC, i.ProductName LIMIT 6",
                rs -> new Seller(rs.getString(1), rs.getLong(2), rs.getLong(3)), from, until, Order.CANCELLED);
        return new Dashboard(days, best, ProductDao.low());
    }
}
