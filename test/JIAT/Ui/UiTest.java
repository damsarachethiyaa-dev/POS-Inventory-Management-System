package JIAT.Ui;

import JIAT.Dao.CategoryDao;
import JIAT.Dao.CustomerDao;
import JIAT.Dao.OrderDao;
import JIAT.Dao.ProductDao;
import JIAT.Dao.UserDao;
import JIAT.Database.Database;
import JIAT.Database.Settings;
import JIAT.Model.Order;
import JIAT.Model.Product;
import JIAT.Report.Reports;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Uses the real window like a person would: signs in, sells, cancels, edits,
 * and checks the database after each step. Works on its own throwaway database.
 * Run: java -Dpos.settings=file JIAT.Ui.UiTest folder-for-pictures x y width height
 */
public class UiTest {

    private static final String DB = "pos_uitest";
    private static MainWindow window;
    private static File folder;
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        folder = new File(args[0]);
        folder.mkdirs();
        Settings mine = Settings.load();
        Settings s = new Settings(mine.server(), mine.port(), DB, mine.user(), mine.password(), "Test Shop");
        File file = File.createTempFile("pos-ui", ".properties");
        file.delete();
        System.setProperty("pos.settings", file.getPath());
        drop(s);
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            e.printStackTrace();
            check("no unexpected errors: " + e, false);
        });
        try {
            SwingUtilities.invokeAndWait(() -> {
                window = MainWindow.create();
                window.setAutoRequestFocus(false);
                window.setBounds(Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]));
                window.setVisible(true);
            });
            firstRun(s);
            signIn();
            sell();
            orders();
            products();
            categories();
            customers();
            staff();
            dashboard();
            cashier();
            smallWindow();
            leaveMidSale();
            emptyShop(s);
        } catch (Throwable e) {
            e.printStackTrace();
            shot("99-stopped-here");
            check("the run finished", false);
        } finally {
            drop(s);
            file.delete();
        }
        System.out.println(passed + " passed, " + failed + " failed");
        Runtime.getRuntime().halt(failed == 0 ? 0 : 1);
    }

    private static void firstRun(Settings s) throws Exception {
        waitFor("the connect screen", () -> button("Connect") != null);
        type("Server", s.server());
        type("Port", s.port());
        type("User name", s.user());
        type("Database", s.database());
        type("Password", "wrong");
        click("Connect");
        waitFor("a wrong password is explained", () -> hasText("did not accept"));
        shot("01-connect");
        type("Password", s.password());
        type("Shop name (printed on bills)", s.shopName());
        click("If this is a new database, fill it with a sample shop");
        click("Connect");
        waitFor("the sign in screen", () -> button("Sign in") != null);
        check("settings were saved", Settings.load().shopName().equals("Test Shop"));
    }

    private static void signIn() throws Exception {
        click("Sign in");
        waitFor("empty sign-in is explained", () -> hasText("Enter your email."));
        type("Email", "admin@pos.com");
        type("Password", "nope");
        click("Sign in");
        waitFor("a wrong password is explained", () -> hasText("don't match"));
        settle();
        shot("02-sign-in");
        type("Password", "admin123");
        click("Sign in");
        waitFor("the till opens", () -> button("Complete sale") != null && button("Add Mineral Water 1L") != null);
        settle();
        shot("03-sell-empty");
        check("nothing to complete yet", !button("Complete sale").isEnabled());
    }

    private static void sell() throws Exception {
        search("Search, or", "cola");
        waitFor("results appear", () -> hasList());
        settle();
        shot("04-search");
        key("Search, or", KeyEvent.VK_ENTER);
        waitFor("cola is added", () -> hasLabel("Cola 1.5L"));
        search("Search, or", "16");
        key("Search, or", KeyEvent.VK_ENTER);
        waitFor("a product number works", () -> hasLabel("Samba Rice 5kg"));
        click("One more");
        click("Add Ballpoint Pen Blue");
        click("Add Ballpoint Pen Blue");
        settle();
        long due = 2 * 420 + 1450 + 2 * 40;
        type("Cash received", "100");
        check("short cash is shown", hasLabel("Still to pay"));
        click("Complete sale");
        waitFor("short cash is refused", () -> hasText("less than"));
        type("Cash received", "");
        for (String k : new String[]{"5", "00", "0"}) {
            click(k);
        }
        settle();
        check("the change is right", hasLabel(JIAT.Model.Money.number(5000 - due)));
        shot("05-sell");
        Product cola = product("Cola 1.5L");
        click("Complete sale");
        waitFor("the sale is saved", () -> hasLabel("Sale saved"));
        settle();
        settle();
        shot("06-saved");
        Order last = OrderDao.since(null).get(0);
        check("the bill total", last.total() == due && last.cash() == 5000 && last.cashier().equals("System Administrator"));
        check("the stock went down", product("Cola 1.5L").quantity() == cola.quantity() - 2);
        File pdf = Reports.saveBill(last, OrderDao.items(last.pk()));
        check("the bill PDF is made", pdf.length() > 1000);
        java.nio.file.Files.move(pdf.toPath(), new File(folder, "bill.pdf").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        click("New sale");
        waitFor("a new sale starts", () -> button("Complete sale") != null);

        search("Search, or", "butter cake");
        key("Search, or", KeyEvent.VK_ENTER);
        waitFor("cake is added", () -> hasLabel("Butter Cake 500g"));
        type("Quantity", "999");
        SwingUtilities.invokeAndWait(() -> field("Quantity").postActionEvent());
        waitFor("too many is refused", () -> hasText("Only 14 Butter Cake 500g in stock"));
        check("the quantity goes back", field("Quantity").getText().equals("1"));
        type("Quantity", "999");
        key("Search, or", KeyEvent.VK_F12);
        waitFor("a refused quantity stops the sale", () -> field("Quantity").getText().equals("1") && button("Complete sale") != null);
        type("Quantity", "2");
        waitFor("the total follows the typing", () -> hasLabel("Rs 1,700"));
        click("Card");
        settle();
        shot("07-card");
        key("Search, or", KeyEvent.VK_F12);
        waitFor("a card sale is saved", () -> hasLabel("Paid by card"));
        check("a quantity still being typed is counted", OrderDao.since(null).get(0).total() == 1700);
        click("New sale");
        waitFor("the search is back", () -> button("Complete sale") != null);
        type("Cash received", "7");
    }

    private static void orders() throws Exception {
        key("Search, or", KeyEvent.VK_ESCAPE);
        click("Orders");
        waitFor("bills are listed", () -> table() != null && table().getRowCount() == 26);
        selectRow(1);
        waitFor("the bill opens", () -> button("Cancel this bill") != null && hasLabel("Samba Rice 5kg"));
        settle();
        shot("08-orders");
        int cola = product("Cola 1.5L").quantity();
        answer("Cancel this bill", "Cancel this bill", "09-confirm");
        waitFor("the bill is cancelled", () -> OrderDao.since(null).get(1).isCancelled());
        check("stock came back", product("Cola 1.5L").quantity() == cola + 2);
        waitFor("the page shows it", () -> hasLabel("Cancelled, stock returned"));
        selectRow(5);
        waitFor("an old bill explains itself", () -> hasText("Items were not recorded"));
        settle();
        shot("10-old-bill");
        search("Bill number", "fernando");
        waitFor("searching bills", () -> table().getRowCount() == 2);
        search("Bill number", "");
        Reports.saveBill(OrderDao.since(null).get(1), OrderDao.items(OrderDao.since(null).get(1).pk())).renameTo(new File(folder, "bill-cancelled.pdf"));
    }

    private static void products() throws Exception {
        click("Products");
        waitFor("products are listed", () -> table() != null && table().getRowCount() == 44);
        settle();
        shot("11-products");
        click("Add product");
        waitFor("missing details are explained", () -> hasText("Enter a name.") && hasText("Enter a price"));
        waitFor("a category must be chosen", () -> hasText("Choose a category."));
        type("Name", "Test Jam 450g");
        SwingUtilities.invokeAndWait(() -> first(javax.swing.JComboBox.class, c -> c.getSelectedIndex() < 0).setSelectedIndex(1));
        type("Price (Rs)", "640");
        type("Stock", "12");
        click("Add product");
        waitFor("the product is added", () -> ProductDao.all().size() == 45 && table().getRowCount() == 45);
        search("Search products", "jam");
        waitFor("searching products", () -> table().getRowCount() == 1);
        selectRow(0);
        waitFor("the product opens", () -> hasLabel("12 in stock now"));
        type("Add stock", "24");
        type("Price (Rs)", "655");
        settle();
        shot("12-edit-product");
        click("Save changes");
        waitFor("restocking works", () -> product("Test Jam 450g").quantity() == 36 && product("Test Jam 450g").price() == 655);
        waitFor("the form shows it", () -> hasLabel("36 in stock now"));
        type("Add stock", "-99");
        click("Save changes");
        waitFor("taking too much is refused", () -> hasText("can't be taken out"));
        answer("Delete", "Delete", null);
        waitFor("the product is deleted", () -> ProductDao.all().size() == 44);
        search("Search products", "");
        click("Low stock only");
        waitFor("low stock filter", () -> table().getRowCount() == (int) ProductDao.low().size());
        click("Low stock only");
    }

    private static void categories() throws Exception {
        click("Categories");
        waitFor("categories are listed", () -> table() != null && table().getRowCount() == 10);
        type("Name", "bakery");
        click("Add category");
        waitFor("a repeated category is refused", () -> hasText("already a category"));
        type("Name", "Frozen Food");
        click("Add category");
        waitFor("the category is added", () -> CategoryDao.all().size() == 11 && table().getRowCount() == 11);
        settle();
        shot("13-categories");
    }

    private static void customers() throws Exception {
        click("Customers");
        waitFor("customers are listed", () -> table() != null && table().getRowCount() == 15);
        AbstractButton pdf = button("Save as PDF");
        check("the PDF button is not cut off " + pdf.getBounds() + pdf.getParent().getBounds(), pdf.getVisibleRect().height == pdf.getHeight());
        type("Name", "Test Buyer");
        type("Email (optional)", "not an email");
        click("Add customer");
        waitFor("a bad email is explained", () -> hasText("Enter an email like"));
        type("Email (optional)", "");
        type("Phone (optional)", "0771234567");
        click("Add customer");
        waitFor("the customer is added", () -> CustomerDao.all().size() == 16 && table().getRowCount() == 16);
        selectRow(1);
        waitFor("the customer opens", () -> button("Save changes") != null);
        settle();
        shot("14-customers");
        answer("Delete", "Delete", null);
        waitFor("a customer with bills is kept", () -> hasText("can't be deleted"));
        Reports.customers(CustomerDao.all()).renameTo(new File(folder, "customers.pdf"));
        Reports.staff(UserDao.all()).renameTo(new File(folder, "staff.pdf"));
        check("both reports are made", new File(folder, "customers.pdf").length() > 1000 && new File(folder, "staff.pdf").length() > 1000);
    }

    private static void staff() throws Exception {
        click("Staff");
        waitFor("staff are listed", () -> table() != null && table().getRowCount() == 8);
        type("Name", "Till Person");
        type("Email (used to sign in)", "till@pos.com");
        type("Password", "123");
        click("Add staff member");
        waitFor("a short password is explained", () -> hasText("at least 6"));
        type("Password", "till1234");
        settle();
        shot("15-staff");
        click("Add staff member");
        waitFor("the cashier is added", () -> UserDao.all().size() == 9 && table().getRowCount() == 9);
        selectRow(0);
        waitFor("my own account opens", () -> button("Save changes") != null);
        check("I can't delete myself", button("Delete") == null);
    }

    private static void dashboard() throws Exception {
        click("Dashboard");
        waitFor("today's figures", () -> hasLabel("Rs 1,700"));
        settle();
        settle();
        shot("16-dashboard");
        click("Restock products");
        waitFor("restock opens the low stock list", () -> table() != null && table().getRowCount() == ProductDao.low().size());
    }

    private static void cashier() throws Exception {
        click("Sign out");
        waitFor("signed out", () -> button("Sign in") != null);
        type("Email", "till@pos.com");
        type("Password", "till1234");
        click("Sign in");
        waitFor("a cashier can sign in", () -> button("Complete sale") != null && button("Add Mineral Water 1L") != null);
        check("a cashier only sees their pages", button("Products") == null && button("Staff") == null && button("Dashboard") == null);
        click("Orders");
        waitFor("a cashier sees bills", () -> table() != null && table().getRowCount() == 26);
        selectRow(0);
        waitFor("a cashier can reprint", () -> button("Print bill") != null);
        settle();
        check("a cashier can't cancel", button("Cancel this bill") == null);
        shot("17-cashier");
        click("Sell");
        waitFor("back at the till", () -> button("Add Mineral Water 1L") != null);
    }

    private static void smallWindow() throws Exception {
        click("Add Mineral Water 1L");
        SwingUtilities.invokeAndWait(() -> window.setSize(window.getMinimumSize()));
        settle();
        shot("18-small");
        for (String name : new String[]{"One more", "Complete sale", "7", "0"}) {
            AbstractButton b = button(name);
            check(name + " still fits in a small window", b != null && b.getVisibleRect().height >= b.getHeight() - 1 && b.getHeight() > 25);
        }
    }

    private static void leaveMidSale() throws Exception {
        click("Walk-in Customer");
        Window picker = question();
        typeIn(picker, "Name or phone number", "sanduni");
        Thread.sleep(150);
        shot(picker, "19-customer");
        clickIn(picker, "Use this customer");
        waitFor("a customer is chosen", () -> button("Sanduni Herath") != null);
        click("Sanduni Herath");
        picker = question();
        clickIn(picker, "New customer");
        clickIn(picker, "Save and use");
        Window open = picker;
        check("a new customer needs a name", open.isShowing());
        typeIn(open, "Name", "Quick Customer");
        shot(open, "20-new-customer");
        clickIn(open, "Save and use");
        waitFor("a new customer is used", () -> button("Quick Customer") != null && CustomerDao.all().size() == 17);
        answer("Sign out", "Go back", "21-leave");
        check("the sale is kept", button("Complete sale") != null && button("Complete sale").isEnabled());
        click("Complete sale");
        waitFor("the last sale is saved", () -> hasLabel("Sale saved"));
        waitFor("the sale goes to that customer", () -> OrderDao.since(null).get(0).customerName().equals("Quick Customer"));
        click("Sign out");
        waitFor("signing out after the sale asks nothing", () -> button("Sign in") != null);
    }

    private static void emptyShop(Settings s) throws Exception {
        click("Change the MySQL connection");
        waitFor("the settings open", () -> button("Connect") != null);
        type("Database", DB + "2");
        click("Connect");
        waitFor("an empty shop asks for its first admin", () -> button("Create account") != null);
        type("Your name", "First Admin");
        type("Email (used to sign in)", "me@shop.lk");
        type("Password", "secret99");
        settle();
        shot("22-first-admin");
        click("Create account");
        waitFor("the empty till opens", () -> button("Complete sale") != null && button("Walk-in Customer") != null);
        settle();
        shot("23-empty-shop");
        click("Dashboard");
        waitFor("the empty dashboard opens", () -> hasLabel("Nothing is running low."));
        settle();
        shot("24-empty-dashboard");
        click("Products");
        waitFor("no products yet", () -> table() != null && table().getRowCount() == 0);
        type("Name", "First Thing");
        type("Price (Rs)", "10");
        click("Add product");
        waitFor("it says a category comes first", () -> hasText("Add a category first"));
    }

    private static Window question() throws Exception {
        long end = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < end) {
            for (Window w : window.getOwnedWindows()) {
                if (w instanceof Dialog && w.isShowing()) {
                    Thread.sleep(150);
                    return w;
                }
            }
            Thread.sleep(25);
        }
        throw new IllegalStateException("No dialog appeared");
    }

    private static void clickIn(Window w, String text) throws Exception {
        AbstractButton b = all(w).stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                .filter(x -> text.equals(x.getText())).findFirst().orElseThrow();
        SwingUtilities.invokeLater(b::doClick);
        Thread.sleep(150);
    }

    private static void typeIn(Window w, String name, String text) throws Exception {
        for (Component c : all(w)) {
            JTextField f = c instanceof JTextField t && name.equals(t.getAccessibleContext().getAccessibleName()) ? t
                    : c instanceof JLabel l && name.equals(l.getText()) && l.getLabelFor() instanceof JTextField t2 ? t2 : null;
            if (f != null) {
                SwingUtilities.invokeAndWait(() -> f.setText(text));
                return;
            }
        }
        throw new IllegalStateException("No field called " + name);
    }

    // ---- Small helpers -----------------------------------------------------

    interface Check extends Callable<Boolean> {
    }

    private static void waitFor(String what, Check condition) throws Exception {
        long end = System.currentTimeMillis() + 6000;
        while (System.currentTimeMillis() < end) {
            SwingUtilities.invokeAndWait(() -> { });
            if (condition.call()) {
                check(what, true);
                return;
            }
            Thread.sleep(25);
        }
        shot("98-timeout");
        check(what, false);
    }

    private static void settle() throws Exception {
        Thread.sleep(320);
        SwingUtilities.invokeAndWait(() -> { });
    }

    private static void check(String what, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAILED: " + what);
        }
    }

    private static List<Component> all(Container root) {
        List<Component> found = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c.isVisible()) {
                found.add(c);
                if (c instanceof Container inner) {
                    found.addAll(all(inner));
                }
            }
        }
        return found;
    }

    private static <T> T first(Class<T> type, Predicate<T> test) {
        return all(window.getRootPane()).stream().filter(type::isInstance).map(type::cast).filter(test).findFirst().orElse(null);
    }

    private static AbstractButton button(String name) {
        return first(AbstractButton.class, b -> name.equals(b.getText()) || name.equals(b.getAccessibleContext().getAccessibleName()));
    }

    private static void click(String name) throws Exception {
        AbstractButton b = button(name);
        if (b == null) {
            throw new IllegalStateException("No button called " + name);
        }
        SwingUtilities.invokeLater(b::doClick);
        Thread.sleep(90);
    }

    private static JTextField field(String name) {
        JTextField byName = first(JTextField.class, f -> f.getAccessibleContext().getAccessibleName() != null
                && f.getAccessibleContext().getAccessibleName().startsWith(name));
        if (byName != null) {
            return byName;
        }
        JLabel label = first(JLabel.class, l -> l.getText() != null && l.getText().startsWith(name) && l.getLabelFor() instanceof JTextField);
        return label == null ? null : (JTextField) label.getLabelFor();
    }

    private static void type(String name, String text) throws Exception {
        JTextField f = field(name);
        if (f == null) {
            throw new IllegalStateException("No field called " + name);
        }
        SwingUtilities.invokeAndWait(() -> f.setText(text));
    }

    private static void search(String name, String text) throws Exception {
        type(name, text);
        SwingUtilities.invokeAndWait(() -> { });
    }

    private static void key(String name, int code) throws Exception {
        JTextField f = field(name);
        SwingUtilities.invokeAndWait(() -> f.dispatchEvent(new KeyEvent(f, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, code, '\n')));
    }

    private static boolean hasLabel(String text) {
        return first(JLabel.class, l -> text.equals(l.getText()) || text.equals(l.getAccessibleContext().getAccessibleName())) != null;
    }

    private static boolean hasText(String part) {
        return first(JLabel.class, l -> l.getText() != null && l.getText().contains(part)) != null;
    }

    private static boolean hasList() {
        return first(javax.swing.JList.class, l -> l.getModel().getSize() > 0) != null;
    }

    private static JTable table() {
        return first(JTable.class, t -> true);
    }

    private static void selectRow(int row) throws Exception {
        SwingUtilities.invokeAndWait(() -> table().setRowSelectionInterval(row, row));
    }

    /** Clicks a button that asks a question, then gives the answer. */
    private static void answer(String clicked, String answer, String picture) throws Exception {
        click(clicked);
        long end = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < end) {
            for (Window w : window.getOwnedWindows()) {
                if (w instanceof Dialog && w.isShowing()) {
                    Thread.sleep(150);
                    if (picture != null) {
                        shot(w, picture);
                    }
                    for (Component c : all(w)) {
                        if (c instanceof AbstractButton b && answer.equals(b.getText())) {
                            SwingUtilities.invokeLater(b::doClick);
                            Thread.sleep(100);
                            return;
                        }
                    }
                }
            }
            Thread.sleep(25);
        }
        throw new IllegalStateException("No question appeared after " + clicked);
    }

    private static void shot(String name) throws Exception {
        shot(window, name);
    }

    private static void shot(Window w, String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Messages from the step before don't belong in the picture.
            all(((javax.swing.RootPaneContainer) w).getRootPane()).stream().filter(Toast.class::isInstance).forEach(t -> t.setVisible(false));
            double scale = w.getGraphicsConfiguration().getDefaultTransform().getScaleX();
            Component root = ((javax.swing.RootPaneContainer) w).getRootPane();
            BufferedImage image = new BufferedImage((int) (root.getWidth() * scale), (int) (root.getHeight() * scale), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.scale(scale, scale);
            root.paint(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", new File(folder, name + ".png"));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
    }

    private static Product product(String name) throws Exception {
        return ProductDao.all().stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
    }

    private static void drop(Settings s) throws Exception {
        try (Connection con = DriverManager.getConnection("jdbc:mysql://" + s.server() + ":" + s.port()
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC", s.user(), s.password());
             Statement st = con.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS " + DB);
            st.executeUpdate("DROP DATABASE IF EXISTS " + DB + "2");
        }
    }
}
