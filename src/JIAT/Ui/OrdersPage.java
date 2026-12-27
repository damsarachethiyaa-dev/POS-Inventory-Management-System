package JIAT.Ui;

import JIAT.Dao.OrderDao;
import JIAT.Model.Money;
import JIAT.Model.Order;
import JIAT.Model.OrderItem;
import JIAT.Model.User;
import JIAT.Report.Reports;
import java.awt.Color;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;

/** Every saved bill, with a copy of the chosen one beside the list. */
final class OrdersPage extends Page {

    private final User user;
    private final JTextField search = Widgets.search("Bill number, customer or cashier");
    private final JComboBox<String> period = new JComboBox<>(new String[]{"All time", "Today", "Last 7 days", "Last 30 days"});
    private final JLabel summary = Widgets.label("", Theme.text(14), Theme.MUTED);
    private final DataTable<Order> table;
    private List<Order> all = List.of();
    private boolean loaded;
    private int showing;

    OrdersPage(User user) {
        super(new MigLayout("insets 24 28 0 28, gap 0, wrap 1", "[grow, fill]", "[][][grow, fill][44!]"),
                new MigLayout("insets 24 26 24 26, gap 0", "[grow, fill]", "[grow, fill]"));
        this.user = user;
        table = new DataTable<>(Order::pk, this::show, List.of(
                new DataTable.Column<>("Bill", 130, Order::number),
                new DataTable.Column<>("Date", 160, Order::when),
                new DataTable.Column<>("Customer", 190, Order::customerName),
                new DataTable.Column<>("Paid by", 80, o -> o.payment() == null ? "" : o.payment()),
                new DataTable.Column<>("Total", 90, Order::total),
                new DataTable.Column<>("State", 120, o -> new DataTable.Mark(o.status(), o.isCancelled() ? Theme.BAD : Theme.GOOD))));
        table.alignHeadings(4);
        JPanel header = new JPanel(new MigLayout("insets 0", "[grow][170!]", "[40!, fill]"));
        header.setOpaque(false);
        header.add(Widgets.label("Orders", Theme.strong(26), Theme.INK));
        header.add(period, "growx");
        work.add(header, "gapbottom 16");
        search.setFont(Theme.text(15));
        work.add(search, "h 44!, gapbottom 8");
        work.add(new JScrollPane(table));
        work.add(summary, "gapleft 14");
        side.setLayout(new MigLayout("insets 24 26 24 26, gap 0", "[grow, fill]", "[grow, fill]"));
        period.addActionListener(e -> refresh());
        Widgets.onChange(search, this::filter);
        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "F2", search::requestFocusInWindow);
        show(null);
    }

    @Override
    void refresh() {
        LocalDate today = LocalDate.now();
        LocalDate from = switch (period.getSelectedIndex()) {
            case 1 -> today;
            case 2 -> today.minusDays(6);
            case 3 -> today.minusDays(29);
            default -> null;
        };
        Async.run(this, () -> OrderDao.since(from), orders -> {
            all = orders;
            loaded = true;
            filter();
            show(table.selectedRow());
        });
    }

    private void filter() {
        String text = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Order> shown = all.stream().filter(o -> (o.number() + " " + o.customerName() + " " + o.cashier())
                .toLowerCase(Locale.ROOT).contains(text)).toList();
        table.setRows(shown, !loaded ? "" : all.isEmpty() ? "No bills in this period." : "No bills match your search.");
        List<Order> counted = shown.stream().filter(o -> !o.isCancelled()).toList();
        summary.setText(counted.size() + (counted.size() == 1 ? " bill, " : " bills, ")
                + Money.rupees(counted.stream().mapToLong(Order::total).sum()));
        if (table.selectedRow() == null) {
            show(null);
        }
    }

    private void show(Order order) {
        int request = ++showing;
        if (order == null) {
            side.removeAll();
            JLabel hint = Widgets.label("Choose a bill to see what was sold.", Theme.text(15), Theme.MUTED);
            hint.setHorizontalAlignment(SwingConstants.CENTER);
            side.add(hint);
            side.revalidate();
            side.repaint();
            return;
        }
        Async.run(this, () -> OrderDao.items(order.pk()), items -> {
            if (request == showing) {
                showBill(order, items);
            }
        });
    }

    private void showBill(Order order, List<OrderItem> items) {
        JPanel p = new JPanel(new MigLayout("insets 0, wrap 1, gap 0, hidemode 3", "[grow, fill]", "[grow, fill][][]"));
        p.setOpaque(false);
        JPanel paper = new Widgets.Card(new MigLayout("insets 22 22 20 22, wrap 2, gap 0", "[grow][right]"), 16);
        paper.add(Widgets.label(order.number(), Theme.strong(19), Theme.INK), "span 2, gapbottom 2");
        paper.add(Widgets.label(order.customerName(), Theme.text(14.5f), Theme.INK), "span 2");
        String when = order.when() == null ? "Date not known" : order.when().format(
                order.when().toLocalTime().equals(java.time.LocalTime.MIDNIGHT) ? DataTable.DATE : DataTable.DATE_TIME);
        paper.add(Widgets.label(order.cashier() == null ? when : when + ", served by " + order.cashier(),
                Theme.text(13), Theme.MUTED), "span 2, wmax 290, gapbottom 14");
        if (items.isEmpty()) {
            paper.add(Widgets.wrapped("Items were not recorded on bills made before version 2.", 280), "span 2, gapbottom 14");
        } else {
            JPanel list = new JPanel(new MigLayout("insets 0 0 0 8, wrap 2, gap 0", "[grow, 40::][right]"));
            list.setBackground(Color.WHITE);
            for (OrderItem item : items) {
                list.add(Widgets.label(item.name(), Theme.text(14.5f), Theme.INK), "wmax 190");
                list.add(Widgets.label(Money.number(item.total()), Theme.text(14.5f), Theme.INK));
                list.add(Widgets.label(item.quantity() + " × " + Money.number(item.price()), Theme.text(13), Theme.MUTED),
                        "span 2, gapbottom 9");
            }
            JScrollPane scroll = new JScrollPane(list);
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            paper.add(scroll, "span 2, growx, hmin 60, gapbottom 10");
        }
        JPanel rule = new JPanel();
        rule.setBackground(Theme.LINE);
        paper.add(rule, "span 2, growx, h 1!, gapbottom 10");
        paper.add(Widgets.label("Total", Theme.text(15), Theme.INK));
        paper.add(Widgets.label(Money.rupees(order.total()), Theme.strong(24), Theme.INK));
        if (order.payment() != null) {
            boolean cash = order.cash() != null;
            paper.add(Widgets.label(cash ? "Cash received" : "Paid by card", Theme.text(14), Theme.MUTED), "gaptop 6");
            paper.add(Widgets.label(Money.number(cash ? order.cash() : order.total()), Theme.text(14), Theme.MUTED), "gaptop 6");
            if (cash) {
                paper.add(Widgets.label("Change", Theme.text(14), Theme.MUTED));
                paper.add(Widgets.label(Money.number(order.change()), Theme.text(14), Theme.MUTED));
            }
        }
        if (order.isCancelled()) {
            paper.add(Widgets.label(items.isEmpty() ? "Cancelled" : "Cancelled, stock returned", Theme.strong(14), Theme.BAD),
                    "span 2, gaptop 10");
        }
        p.add(paper, "aligny top, growy 0, hmax 100%");

        JButton print = Widgets.secondary("Print bill");
        JButton open = Widgets.secondary("Open PDF");
        print.addActionListener(e -> Async.run(this, () -> {
            Reports.printBill(order, items);
            return true;
        }, ok -> { }));
        open.addActionListener(e -> Async.run(this, () -> {
            Reports.open(Reports.saveBill(order, items));
            return true;
        }, ok -> { }));
        JPanel buttons = new JPanel(new MigLayout("insets 0, gap 10", "[grow, fill, sg][grow, fill, sg]"));
        buttons.setOpaque(false);
        buttons.add(print, "h 48!");
        buttons.add(open, "h 48!");
        p.add(buttons, "gaptop 14");
        if (user.isAdmin() && !order.isCancelled()) {
            JButton cancel = Widgets.danger("Cancel this bill");
            cancel.addActionListener(e -> cancel(order, !items.isEmpty(), cancel));
            p.add(cancel, "h 48!, gaptop 10");
        }
        side.removeAll();
        side.add(p);
        side.revalidate();
        side.repaint();
    }

    private void cancel(Order order, boolean hasItems, JButton button) {
        String detail = hasItems ? "Its products go back into stock and it leaves your sales figures. The bill stays in this list."
                : "It leaves your sales figures. This old bill has no items recorded, so stock won't change.";
        if (!Widgets.confirm(this, "Cancel " + order.number() + "?", detail, "Cancel this bill")) {
            return;
        }
        button.setEnabled(false);
        Async.run(this, () -> {
            OrderDao.cancel(order.pk());
            return true;
        }, ok -> {
            Toast.show(this, order.number() + " was cancelled.");
            refresh();
        }, problem -> {
            Toast.show(this, problem);
            refresh();
        });
    }
}
