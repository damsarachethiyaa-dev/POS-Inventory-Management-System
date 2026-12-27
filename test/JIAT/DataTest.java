package JIAT;

import JIAT.Common.UserMessage;
import JIAT.Dao.CategoryDao;
import JIAT.Dao.CustomerDao;
import JIAT.Dao.OrderDao;
import JIAT.Dao.ProductDao;
import JIAT.Dao.StatsDao;
import JIAT.Dao.UserDao;
import JIAT.Database.Database;
import JIAT.Database.Settings;
import JIAT.Model.Cart;
import JIAT.Model.Order;
import JIAT.Model.Product;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Checks the sales and stock rules against a real MySQL server. It makes its
 * own throwaway database (pos_autotest) and drops it at the end.
 * Run: java -cp ... JIAT.DataTest   (uses the login in db.properties)
 */
public class DataTest {

    private static final String DB = "pos_autotest";
    private static int passed;
    private static int failed;

    interface Task {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        Settings mine = Settings.load();
        Settings s = new Settings(mine.server(), mine.port(), DB, mine.user(), mine.password(), "Test shop");
        drop(s);
        try {
            check("a missing database is created", Database.prepare(s, true));
            check("opening it again creates nothing", !Database.prepare(s, true));
            samples();
            cart();
            sales();
            twoTillsAtOnce();
            stock();
            deletes();
            people();
            oldDatabase(s);
            emptyShop(s);
            refuses("a wrong password", "did not accept", () -> Database.prepare(
                    new Settings(s.server(), s.port(), DB, s.user(), "wrong-password", ""), false));
            refuses("an unsafe database name", "letters", () -> Database.prepare(
                    new Settings(s.server(), s.port(), "x`; drop", s.user(), s.password(), ""), false));
            refuses("a server that is not running", "not answering", () -> Database.prepare(
                    new Settings("localhost", "3999", DB, s.user(), s.password(), ""), false));
        } finally {
            drop(s);
        }
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void samples() throws Exception {
        check("44 sample products", ProductDao.all().size() == 44);
        check("24 sample bills", OrderDao.since(null).size() == 24);
        check("text dates become real dates", OrderDao.since(null).stream().allMatch(o -> o.when() != null));
        check("low stock uses the product's own level", ProductDao.low().stream().allMatch(Product::isLow));
        check("eight popular products", ProductDao.popular(8).size() == 8);
    }

    private static void cart() throws Exception {
        Cart cart = new Cart();
        Product p = product("Wireless Mouse");
        for (int i = 0; i < p.quantity(); i++) {
            cart.add(p);
        }
        check("the cart holds all the stock", cart.quantityOf(p.id()) == p.quantity());
        check("but not one more", !cart.add(p) && cart.quantityOf(p.id()) == p.quantity());
        check("total is price times quantity", cart.total() == (long) p.price() * p.quantity());
        cart.setQuantity(p, 0);
        check("zero removes the line", cart.isEmpty());
        cart.add(p);
        check("a deleted product leaves the cart", cart.refresh(List.of()).equals(List.of(p.name())) && cart.isEmpty());
    }

    private static void sales() throws Exception {
        Product cola = product("Cola 1.5L");
        Product rice = product("Samba Rice 5kg");
        Cart cart = new Cart();
        cart.setQuantity(cola, 2);
        cart.add(rice);
        Order bill = OrderDao.checkout(cart.lines(), 1, Order.CASH, 5000, "Tester");
        check("bill total", bill.total() == 2 * cola.price() + rice.price());
        check("change", bill.change() == 5000 - bill.total());
        check("bill number", bill.number().matches("Bill-\\d{8}"));
        check("bill is dated today", bill.when().toLocalDate().equals(LocalDate.now()));
        check("both items are kept", OrderDao.items(bill.pk()).size() == 2);
        check("stock went down", product("Cola 1.5L").quantity() == cola.quantity() - 2);
        check("today's sales", StatsDao.dashboard(LocalDate.now(), 14).today().sales() == bill.total());
        check("best seller", StatsDao.dashboard(LocalDate.now(), 14).bestSellers().get(0).name().equals("Cola 1.5L"));

        int before = OrderDao.since(null).size();
        refuses("too little cash", "less than", () -> OrderDao.checkout(cart.lines(), 1, Order.CASH, 10, "Tester"));
        refuses("an empty sale", "Add a product", () -> OrderDao.checkout(List.of(), 1, Order.CARD, null, "Tester"));
        List<Cart.Line> tooMany = List.of(new Cart.Line(product("Cola 1.5L"), 1), new Cart.Line(rice, 9999));
        int colaNow = product("Cola 1.5L").quantity();
        refuses("more than the stock", "isn't enough", () -> OrderDao.checkout(tooMany, 1, Order.CARD, null, "Tester"));
        check("a refused sale changes no stock", product("Cola 1.5L").quantity() == colaNow);
        check("a refused sale saves no bill", OrderDao.since(null).size() == before);

        OrderDao.cancel(bill.pk());
        check("cancelling returns the stock", product("Cola 1.5L").quantity() == cola.quantity());
        check("cancelled bills leave the figures", StatsDao.dashboard(LocalDate.now(), 14).today().sales() == 0);
        refuses("cancelling twice", "already cancelled", () -> OrderDao.cancel(bill.pk()));
        check("stock was returned once", product("Cola 1.5L").quantity() == cola.quantity());
    }

    /** Twelve tills all try to sell the same product, which has too little stock for all of them. */
    private static void twoTillsAtOnce() throws Exception {
        Product cake = product("Butter Cake 500g");
        int each = 2;
        int tills = cake.quantity() / each + 5;
        AtomicInteger sold = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        Thread[] threads = new Thread[tills];
        for (int i = 0; i < tills; i++) {
            threads[i] = new Thread(() -> {
                try {
                    go.await();
                    OrderDao.checkout(List.of(new Cart.Line(cake, each)), 1, Order.CARD, null, "Till");
                    sold.incrementAndGet();
                } catch (Exception e) {
                    // Expected for the tills that came too late.
                }
            });
            threads[i].start();
        }
        go.countDown();
        for (Thread t : threads) {
            t.join();
        }
        check("tills selling together never oversell", sold.get() == cake.quantity() / each
                && product("Butter Cake 500g").quantity() == cake.quantity() % each);
    }

    private static void stock() throws Exception {
        Product p = product("Butter 200g");
        ProductDao.update(p.id(), p.name(), 20, p.price(), p.description(), p.categoryId(), 10);
        check("restocking adds to the stock", product("Butter 200g").quantity() == p.quantity() + 20);
        check("the low stock level is saved", !product("Butter 200g").isLow());
        refuses("taking out more than there is", "can't be taken out", () ->
                ProductDao.update(p.id(), p.name(), -9999, p.price(), p.description(), p.categoryId(), 10));
    }

    private static void deletes() throws Exception {
        Cart cart = new Cart();
        cart.add(product("Red Rice 5kg"));
        Order bill = OrderDao.checkout(cart.lines(), 2, Order.CARD, null, "Tester");
        ProductDao.delete(product("Red Rice 5kg").id());
        check("deleting a product keeps old bills", OrderDao.items(bill.pk()).get(0).name().equals("Red Rice 5kg"));
        OrderDao.cancel(bill.pk());
        check("a bill with a deleted product can be cancelled", OrderDao.byId(bill.pk()).isCancelled());
        refuses("deleting a category in use", "still has", () -> CategoryDao.delete(1));
        refuses("a second category with the same name", "already a category", () -> CategoryDao.add("Bakery"));
        CategoryDao.add("Toys");
        CategoryDao.delete(CategoryDao.all().stream().filter(c -> c.name().equals("Toys")).findFirst().get().id());
        check("an empty category can be deleted", CategoryDao.all().size() == 10);
        refuses("deleting a customer with bills", "can't be deleted", () -> CustomerDao.delete(2));
    }

    private static void people() throws Exception {
        check("a sample password works", UserDao.signIn("admin@pos.com", "admin123").isAdmin());
        check("and again after it was hashed", UserDao.signIn("admin@pos.com", "admin123").isAdmin());
        refuses("a wrong sign-in", "don't match", () -> UserDao.signIn("admin@pos.com", "nope"));
        refuses("a switched-off account", "switched off", () -> UserDao.signIn("thilina@pos.com", "Thilina@123"));
        UserDao.add("Cashier", "Test Cashier", "", "till@pos.com", "", "Active", "secret12");
        check("a cashier can sign in", !UserDao.signIn("till@pos.com", "secret12").isAdmin());
        refuses("the same email twice", "already uses", () ->
                UserDao.add("Cashier", "Copy", "", "till@pos.com", "", "Active", "secret12"));
        for (var u : UserDao.all()) {
            if (u.isAdmin() && u.id() != 1) {
                UserDao.delete(u.id());
            }
        }
        refuses("deleting the last admin", "only active admin", () -> UserDao.delete(1));
        refuses("demoting the last admin", "only active admin", () ->
                UserDao.update(1, "Cashier", "A", "", "admin@pos.com", "", "Active", ""));
        UserDao.update(1, "Admin", "New Name", "", "admin@pos.com", "", "Active", "");
        check("a blank password keeps the old one", UserDao.signIn("admin@pos.com", "admin123").name().equals("New Name"));
    }

    /** A version 1 database: the original tables with no version 2 columns. */
    private static void oldDatabase(Settings s) throws Exception {
        try (Connection con = Database.connect(); Statement st = con.createStatement()) {
            st.executeUpdate("DROP TABLE order_item");
            st.executeUpdate("ALTER TABLE orderdetails DROP COLUMN CreatedAt, DROP COLUMN PaymentMethod,"
                    + " DROP COLUMN CashReceived, DROP COLUMN CashierName, DROP COLUMN Status");
            st.executeUpdate("ALTER TABLE product DROP COLUMN LowStockAt");
            st.executeUpdate("UPDATE orderdetails SET OrderDate = 'unknown' WHERE Order_Pk = 1");
        }
        int products = ProductDaoCount();
        Database.prepare(s, false);
        check("upgrading keeps every product", ProductDao.all().size() == products);
        check("an unreadable old date is still listed", OrderDao.byId(1).when() == null);
        Cart cart = new Cart();
        cart.add(product("Cola 1.5L"));
        check("an upgraded database can sell", OrderDao.checkout(cart.lines(), 1, Order.CARD, null, "T").total() == 420);
    }

    private static int ProductDaoCount() throws Exception {
        try (Connection con = Database.connect(); Statement st = con.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM product")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void emptyShop(Settings s) throws Exception {
        drop(s);
        Database.prepare(s, false);
        check("an empty shop has no products", ProductDao.all().isEmpty() && ProductDao.popular(8).isEmpty());
        check("an empty shop has a walk-in customer", CustomerDao.all().size() == 1);
        check("an empty shop needs its first admin", !UserDao.hasAdmin());
        check("the dashboard works with nothing sold", StatsDao.dashboard(LocalDate.now(), 14).sales() == 0);
    }

    private static Product product(String name) throws Exception {
        return ProductDao.all().stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
    }

    private static void check(String what, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAILED: " + what);
        }
    }

    private static void refuses(String what, String expected, Task task) {
        try {
            task.run();
            check("refuses " + what, false);
        } catch (UserMessage e) {
            check("refuses " + what + " (said: " + e.getMessage() + ")", e.getMessage().contains(expected));
        } catch (Exception e) {
            e.printStackTrace();
            check("refuses " + what, false);
        }
    }

    private static void drop(Settings s) throws Exception {
        try (Connection con = DriverManager.getConnection("jdbc:mysql://" + s.server() + ":" + s.port()
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC", s.user(), s.password());
             Statement st = con.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS " + DB);
        }
    }
}
