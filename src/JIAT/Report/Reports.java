package JIAT.Report;

import JIAT.Common.UserMessage;
import JIAT.Database.Database;
import JIAT.Model.Customer;
import JIAT.Model.Money;
import JIAT.Model.Order;
import JIAT.Model.OrderItem;
import JIAT.Model.User;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.filechooser.FileSystemView;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

/** Fills the JasperReports templates and saves, opens or prints the result. */
public final class Reports {

    private Reports() {
    }

    /** Sends the bill to a printer the user picks. */
    public static void printBill(Order order, List<OrderItem> items) throws UserMessage {
        try {
            JasperPrintManager.printReport(bill(order, items), true);
        } catch (JRException e) {
            throw new UserMessage("The bill could not be printed. Check the printer and try again.", e);
        }
    }

    public static File saveBill(Order order, List<OrderItem> items) throws UserMessage {
        return save(bill(order, items), order.number());
    }

    public static File customers(List<Customer> customers) throws UserMessage {
        return save(fill("customerReport", shop(), rows(customers.stream().map(c -> Map.<String, Object>of(
                "COLUMN_0", String.valueOf(c.id()), "COLUMN_1", c.name(), "COLUMN_2", c.mobile(), "COLUMN_3", c.email(),
                "COLUMN_4", Money.number(c.bills()), "COLUMN_5", Money.number(c.spent()))).toList())),
                "Customers " + stamp());
    }

    public static File staff(List<User> users) throws UserMessage {
        return save(fill("userReport", shop(), rows(users.stream().map(u -> Map.<String, Object>of(
                "COLUMN_0", String.valueOf(u.id()), "COLUMN_1", u.name(), "COLUMN_2", u.role(), "COLUMN_3", u.email(),
                "COLUMN_4", u.mobile(), "COLUMN_5", u.address(), "COLUMN_6", u.status())).toList())),
                "Staff " + stamp());
    }

    public static void open(File file) throws UserMessage {
        try {
            Desktop.getDesktop().open(file);
        } catch (IOException | UnsupportedOperationException | IllegalArgumentException e) {
            throw new UserMessage("Saved to " + file + ", but no program could open it.", e);
        }
    }

    /** Documents\POS Reports, made when it is first needed. */
    public static File folder() {
        File folder = new File(FileSystemView.getFileSystemView().getDefaultDirectory(), "POS Reports");
        folder.mkdirs();
        return folder;
    }

    static JasperPrint bill(Order order, List<OrderItem> items) throws UserMessage {
        Map<String, Object> p = new HashMap<>();
        p.put("SHOP", Database.settings().shopName());
        p.put("NUMBER", order.number());
        p.put("DATE", order.when() == null ? "" : order.when().format(DateTimeFormatter.ofPattern(
                order.when().toLocalTime().equals(LocalTime.MIDNIGHT) ? "dd-MM-yyyy" : "dd-MM-yyyy HH:mm")));
        p.put("CUSTOMER", order.customerName());
        p.put("CASHIER", order.cashier());
        p.put("TOTAL", Money.number(order.total()));
        p.put("PAYMENT", order.payment());
        p.put("CASH", order.cash() == null ? null : Money.number(order.cash()));
        p.put("CHANGE", order.cash() == null ? null : Money.number(order.change()));
        p.put("CANCELLED", order.isCancelled());
        JRDataSource lines = items.isEmpty() ? new JREmptyDataSource() : rows(items.stream().map(i -> Map.<String, Object>of(
                "NAME", i.name(), "EACH", i.quantity() + " x " + Money.number(i.price()),
                "AMOUNT", Money.number(i.total()))).toList());
        return fill("bill", p, lines);
    }

    private static Map<String, Object> shop() {
        Map<String, Object> p = new HashMap<>();
        p.put("SHOP", Database.settings().shopName());
        return p;
    }

    private static JRDataSource rows(List<Map<String, Object>> rows) {
        return new JRMapCollectionDataSource(rows.stream().<Map<String, ?>>map(r -> r).collect(Collectors.toList()));
    }

    private static JasperPrint fill(String template, Map<String, Object> parameters, JRDataSource data) throws UserMessage {
        try (InputStream in = Reports.class.getResourceAsStream(template + ".jasper")) {
            if (in == null) {
                throw new UserMessage("The report template " + template + " is missing from the program.");
            }
            return JasperFillManager.fillReport(in, parameters, data);
        } catch (JRException | IOException e) {
            throw new UserMessage("The PDF could not be made.", e);
        }
    }

    private static File save(JasperPrint print, String name) throws UserMessage {
        File file = new File(folder(), name.replaceAll("[^A-Za-z0-9 ._-]", "_") + ".pdf");
        try {
            JasperExportManager.exportReportToPdfFile(print, file.getPath());
            return file;
        } catch (JRException e) {
            throw new UserMessage("The PDF could not be saved. If " + file.getName() + " is open, close it and try again.", e);
        }
    }

    private static String stamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HHmmss"));
    }
}
