package JIAT.Ui;

import JIAT.Dao.OrderDao;
import JIAT.Dao.ProductDao;
import JIAT.Dao.CustomerDao;
import JIAT.Model.Cart;
import JIAT.Model.Customer;
import JIAT.Model.Money;
import JIAT.Model.Order;
import JIAT.Model.OrderItem;
import JIAT.Model.Product;
import JIAT.Model.User;
import JIAT.Report.Reports;
import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.miginfocom.swing.MigLayout;

/** The till: find products on the left, take the money on the right. */
final class SellPage extends Page {

    private static final String QUICK = "wrap 4, insets 0, gap 10, hidemode 3";

    private final User cashier;
    private final Cart cart = new Cart();
    private List<Product> products = new ArrayList<>();
    private Customer customer;

    private final JTextField search = Widgets.search("Search, or type a product number, then press Enter");
    private final JButton customerButton = Widgets.secondary("Customer");
    private final Lines lines = new Lines();
    private final JLabel quickTitle = Widgets.label("Quick add", Theme.strong(14), Theme.INK);
    private final JPanel quick = new JPanel(new MigLayout(QUICK, "[grow, fill, sg]".repeat(4), "[78!, fill]"));

    private final JPanel pay = new JPanel(new MigLayout("insets 0, wrap 1, gap 0, hidemode 3", "[grow, fill]", "[][][][][][grow, bottom][]"));
    private final Amount total = new Amount();
    private final Segments method = new Segments(this::methodChanged, Order.CASH, Order.CARD);
    private final JTextField cash = new JTextField();
    private final JLabel changeLabel = Widgets.label("Change", Theme.text(16), Theme.MUTED);
    private final JLabel change = Widgets.label("0", Theme.strong(22), Theme.MUTED);
    private final JPanel cashPart = new JPanel(new MigLayout("insets 0, gap 0, wrap 2", "[][grow, fill]", "[44!][40!][]"));
    private final JLabel cardPart = Widgets.wrapped("Take the payment on the card machine first, then complete the sale here.", 320);
    private final JButton[] notes = {note(), note(), note()};
    private final JPanel keypad = keypad();
    private final JButton complete = Widgets.primary("Complete sale");
    private final Fade sideFade = new Fade();
    private JComponent sideNow;

    SellPage(User cashier) {
        super(new MigLayout("insets 24 28 24 28, gap 0, wrap 1, hidemode 3", "[grow, fill]", "[][][grow, fill][][]"),
                new MigLayout("insets 24 26 24 26, gap 0", "[grow, fill]", "[grow, fill]"));
        this.cashier = cashier;
        buildWork();
        buildPay();
        sideFade.setOpaque(false);
        sideFade.setBackground(Theme.BACK);
        side.add(sideFade);
        showSide(pay);
        update();

        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "F2", search::requestFocusInWindow);
        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "F4", () -> {
            method.select(0);
            cash.requestFocusInWindow();
        });
        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "F12", () -> {
            if (sideNow == pay) {
                complete.doClick();
            }
        });
    }

    private void buildWork() {
        JPanel header = new JPanel(new MigLayout("insets 0", "[grow][]"));
        header.setOpaque(false);
        header.add(Widgets.label("Current sale", Theme.strong(26), Theme.INK));
        customerButton.setIcon(Icons.CUSTOMERS.at(17));
        customerButton.setIconTextGap(8);
        customerButton.setToolTipText("Choose who is buying");
        customerButton.addActionListener(e -> new CustomerPicker(this, c -> {
            customer = c;
            customerButton.setText(c.name());
        }).open());
        header.add(customerButton, "h 40!");
        work.add(header, "gapbottom 16");

        search.setFont(Theme.text(16));
        search.setToolTipText("F2");
        work.add(search, "h 50!, gapbottom 12");
        new SearchList<>(search, new ProductLook(), this::find, this::addToCart);

        JScrollPane scroll = new JScrollPane(lines);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        work.add(scroll, "h 60::");

        work.add(quickTitle, "gaptop 14, gapbottom 10");
        quick.setOpaque(false);
        work.add(quick);
        work.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                fitQuick();
            }
        });
    }

    private void buildPay() {
        pay.setOpaque(false);
        pay.add(Widgets.label("Total to pay", Theme.text(15), Theme.MUTED));
        pay.add(total, "h 60:76:76, gapbottom 14");
        pay.add(method, "gapbottom 12");

        cash.setFont(Theme.strong(22));
        cash.setHorizontalAlignment(SwingConstants.RIGHT);
        cash.putClientProperty(FlatClientProperties.STYLE, "background: #EEF0F2; borderWidth: 0; focusWidth: 0;"
                + "innerFocusWidth: 0; margin: 0,0,0,0; borderColor: #EEF0F2; focusedBorderColor: #EEF0F2");
        cash.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Exact");
        cash.setToolTipText("F4");
        cash.getAccessibleContext().setAccessibleName("Cash received");
        Widgets.limit(cash, 9, "\\d*");
        Widgets.onChange(cash, this::updateChange);
        cash.addActionListener(e -> complete.doClick());
        cashPart.setOpaque(false);
        JLabel received = Widgets.label("Cash received", Theme.text(16), Theme.INK);
        received.setLabelFor(cash);
        cashPart.add(received);
        cashPart.add(cash);
        cashPart.add(changeLabel);
        change.setHorizontalAlignment(SwingConstants.RIGHT);
        cashPart.add(change);
        JPanel noteRow = new JPanel(new MigLayout("insets 0, gap 8", "[grow, fill, sg]".repeat(3)));
        noteRow.setOpaque(false);
        for (JButton b : notes) {
            noteRow.add(b, "h 38!");
        }
        cashPart.add(noteRow, "span 2, growx, gaptop 10");
        pay.add(cashPart);
        cardPart.setVisible(false);
        pay.add(cardPart, "gaptop 6");
        pay.add(keypad, "cell 0 5, gaptop 14, gapbottom 12");
        complete.setFont(Theme.strong(18));
        complete.setToolTipText("F12");
        complete.addActionListener(e -> completeSale());
        pay.add(complete, "cell 0 6, h 64!");
    }

    private JButton note() {
        JButton b = Widgets.secondary("");
        b.setFocusable(false);
        b.addActionListener(e -> cash.setText(b.getName()));
        return b;
    }

    private JPanel keypad() {
        JPanel p = new JPanel(new MigLayout("insets 0, gap 8!, wrap 3", "[grow, fill, sg]".repeat(3), "[36:64:66, fill]"));
        p.setOpaque(false);
        for (String key : new String[]{"7", "8", "9", "4", "5", "6", "1", "2", "3", "00", "0", "back"}) {
            boolean back = key.equals("back");
            JButton b = Widgets.secondary(back ? "" : key);
            b.setFont(Theme.strong(21));
            b.setFocusable(false);
            if (back) {
                b.setIcon(Icons.BACKSPACE.at(24));
                b.getAccessibleContext().setAccessibleName("Delete the last digit");
            }
            b.addActionListener(e -> {
                String now = cash.getText();
                cash.setText(back ? now.substring(0, Math.max(0, now.length() - 1)) : now.isEmpty() && key.startsWith("0") ? "" : now + key);
            });
            p.add(b);
        }
        return p;
    }

    /** Short windows lose the second row of quick products, then all of it. */
    private void fitQuick() {
        int height = work.getHeight();
        int rows = height > 740 ? 2 : height > 560 ? 1 : 0;
        for (int i = 0; i < quick.getComponentCount(); i++) {
            quick.getComponent(i).setVisible(i < rows * 4);
        }
        boolean any = rows > 0 && quick.getComponentCount() > 0;
        quick.setVisible(any);
        quickTitle.setVisible(any);
        work.revalidate();
    }

    @Override
    void refresh() {
        Async.run(this, () -> new Data(ProductDao.all(), ProductDao.popular(8), CustomerDao.all()), data -> {
            products = data.products();
            Customer wanted = customer;
            customer = data.customers().stream().filter(c -> wanted != null && c.id() == wanted.id()).findFirst()
                    .or(() -> walkIn(data.customers())).orElse(null);
            customerButton.setText(customer == null ? "Choose customer" : customer.name());
            quick.removeAll();
            data.popular().forEach(p -> quick.add(new QuickButton(p)));
            fitQuick();
            List<String> changed = cart.refresh(products);
            if (!changed.isEmpty()) {
                Toast.show(this, "Stock changed, so the sale was updated: " + String.join(", ", changed) + ".");
            }
            update();
        });
        search.requestFocusInWindow();
    }

    private record Data(List<Product> products, List<Product> popular, List<Customer> customers) {
    }

    private static java.util.Optional<Customer> walkIn(List<Customer> all) {
        return all.stream().filter(c -> c.name().equalsIgnoreCase(Customer.WALK_IN)).findFirst()
                .or(() -> all.stream().findFirst());
    }

    /** An exact product number comes first, then names containing every word typed. */
    private List<Product> find(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).split("\\s+");
        List<Product> found = new ArrayList<>();
        products.stream().filter(p -> String.valueOf(p.id()).equals(text)).forEach(found::add);
        products.stream().filter(p -> !found.contains(p)).filter(p -> {
            String all = (p.name() + " " + p.categoryName()).toLowerCase(Locale.ROOT);
            for (String word : words) {
                if (!all.contains(word)) {
                    return false;
                }
            }
            return true;
        }).limit(8L - found.size()).forEach(found::add);
        return found;
    }

    private void addToCart(Product p) {
        setQuantity(p, cart.quantityOf(p.id()) + 1);
        lines.reveal(p.id());
    }

    private void setQuantity(Product p, int quantity) {
        if (!cart.setQuantity(p, quantity)) {
            Toast.show(this, p.quantity() == 0 ? p.name() + " is out of stock."
                    : "Only " + p.quantity() + " " + p.name() + " in stock.");
        }
        if (sideNow != pay && !cart.isEmpty()) {
            showSide(pay);
        }
        update();
    }

    private void update() {
        lines.show(cart.lines());
        total.set(cart.total());
        complete.setEnabled(!cart.isEmpty());
        long due = cart.total();
        long[] offers = {due, roundUp(Math.max(1, due), 1000), roundUp(Math.max(1, due), 5000)};
        for (int i = 0; i < notes.length; i++) {
            boolean repeated = i > 0 && offers[i] == offers[i - 1];
            long amount = repeated ? offers[i] + (i == 1 ? 1000 : 5000) : offers[i];
            offers[i] = amount;
            notes[i].setText(i == 0 ? "Exact" : Money.number(amount));
            notes[i].setName(String.valueOf(amount));
            notes[i].setEnabled(due > 0);
        }
        updateChange();
    }

    private static long roundUp(long amount, long step) {
        return (amount + step - 1) / step * step;
    }

    private void updateChange() {
        long due = cart.total();
        long given = cash.getText().isEmpty() ? due : Long.parseLong(cash.getText());
        boolean enough = given >= due;
        changeLabel.setText(enough ? "Change" : "Still to pay");
        change.setText(Money.number(Math.abs(given - due)));
        Color color = !enough ? Theme.BAD : given > due && due > 0 ? Theme.GOOD : Theme.MUTED;
        changeLabel.setForeground(color);
        change.setForeground(color);
    }

    private void methodChanged(String choice) {
        boolean byCash = choice.equals(Order.CASH);
        cashPart.setVisible(byCash);
        cardPart.setVisible(!byCash);
        keypad.setVisible(byCash);
    }

    private void completeSale() {
        if (!lines.takeTyped()) {
            return;
        }
        if (cart.isEmpty() || !complete.isEnabled()) {
            return;
        }
        if (customer == null) {
            Toast.show(this, "Choose a customer first.");
            return;
        }
        boolean byCash = method.selected() == 0;
        long due = cart.total();
        long given = cash.getText().isEmpty() ? due : Long.parseLong(cash.getText());
        if (byCash && given < due) {
            Toast.show(this, "The cash received is less than " + Money.rupees(due) + ".");
            cash.requestFocusInWindow();
            return;
        }
        List<Cart.Line> sold = cart.lines();
        int buyer = customer.id();
        complete.setEnabled(false);
        complete.setText("Saving...");
        Async.run(this, () -> {
            Order order = OrderDao.checkout(sold, buyer, byCash ? Order.CASH : Order.CARD, byCash ? (int) Math.min(given, Integer.MAX_VALUE) : null,
                    cashier.name());
            return new Saved(order, OrderDao.items(order.pk()));
        }, saved -> {
            complete.setText("Complete sale");
            cart.clear();
            cash.setText("");
            method.select(0);
            customer = null;
            showSide(done(saved));
            refresh();
        }, problem -> {
            complete.setText("Complete sale");
            Toast.show(this, problem);
            refresh();
        });
    }

    private record Saved(Order order, List<OrderItem> items) {
    }

    /** What the cashier sees after a sale: the change to hand over, then the bill. */
    private JPanel done(Saved saved) {
        Order order = saved.order();
        JPanel p = new JPanel(new MigLayout("insets 0, wrap 1, gap 0", "[grow, fill]", "[][][][][]push[][][]"));
        p.setOpaque(false);
        JLabel title = Widgets.label("Sale saved", Theme.strong(18), Theme.GOOD);
        title.setIcon(Icons.CHECK.at(22));
        title.setIconTextGap(8);
        p.add(title);
        p.add(Widgets.label(order.number(), Theme.text(15), Theme.MUTED), "gaptop 4, gapbottom 26");
        boolean byCash = Order.CASH.equals(order.payment());
        p.add(Widgets.label(byCash ? "Give change" : "Paid by card", Theme.text(15), Theme.MUTED));
        Amount amount = new Amount();
        amount.setNow(byCash ? order.change() : order.total());
        p.add(amount, "h 76!");
        p.add(Widgets.label(byCash ? Money.rupees(order.cash()) + " received for " + Money.rupees(order.total())
                : "Nothing to hand back", Theme.text(15), Theme.MUTED));
        JButton print = Widgets.secondary("Print bill");
        JButton open = Widgets.secondary("Open PDF");
        JButton next = Widgets.primary("New sale");
        next.setFont(Theme.strong(18));
        print.addActionListener(e -> Async.run(this, () -> {
            Reports.printBill(order, saved.items());
            return true;
        }, ok -> { }));
        open.addActionListener(e -> Async.run(this, () -> {
            Reports.open(Reports.saveBill(order, saved.items()));
            return true;
        }, ok -> { }));
        next.addActionListener(e -> {
            showSide(pay);
            search.requestFocusInWindow();
        });
        Widgets.onKey(next, JComponent.WHEN_FOCUSED, "ENTER", next::doClick);
        p.add(print, "h 50!, gapbottom 8");
        p.add(open, "h 50!, gapbottom 12");
        p.add(next, "h 64!");
        return p;
    }

    boolean hasSale() {
        return !cart.isEmpty();
    }

    private void showSide(JComponent panel) {
        sideNow = panel;
        sideFade.show(panel);
    }

    /** The big total. It counts to the new amount so a change is easy to notice. */
    private static final class Amount extends JLabel {

        private long shown;
        private long target;
        private javax.swing.Timer timer;

        Amount() {
            setFont(Theme.strong(56));
            setForeground(Theme.INK);
            setNow(0);
        }

        void setNow(long amount) {
            shown = amount;
            target = amount;
            setText(Money.rupees(amount));
        }

        void set(long amount) {
            if (amount == target) {
                return;
            }
            target = amount;
            if (timer != null) {
                timer.stop();
            }
            if (!isShowing()) {
                setNow(amount);
                return;
            }
            long from = shown;
            timer = Motion.run(220, t -> {
                shown = Math.round(from + (amount - from) * t);
                setText(Money.rupees(shown));
            }, null);
        }

        /** Shrinks long totals to fit, and draws "Rs" smaller than the number. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smoothText(g2);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setColor(getForeground());
            String number = Money.number(shown);
            Font small = Theme.strong(24);
            int prefix = g2.getFontMetrics(small).stringWidth("Rs ") + 6;
            float size = 58;
            while (size > 24 && g2.getFontMetrics(Theme.strong(size)).stringWidth(Money.number(target)) + prefix > getWidth()) {
                size -= 2;
            }
            int base = (int) (getHeight() / 2.0 + size * 0.36);
            g2.setFont(small);
            g2.drawString("Rs", 0, base);
            g2.setFont(Theme.strong(size));
            g2.drawString(number, prefix, base);
            g2.dispose();
        }
    }

    /** The products being sold. */
    private final class Lines extends JPanel implements Scrollable {

        private final java.util.Map<Integer, LineRow> rows = new java.util.LinkedHashMap<>();

        Lines() {
            super(new MigLayout("insets 0, gap 0, wrap 1", "[grow, fill]"));
            setBackground(Theme.SURFACE);
        }

        /** Reuses rows that are still there, so buttons keep the focus while counting up. */
        void show(List<Cart.Line> list) {
            List<Integer> ids = list.stream().map(l -> l.product().id()).toList();
            rows.entrySet().removeIf(e -> {
                if (!ids.contains(e.getKey())) {
                    remove(e.getValue());
                    return true;
                }
                return false;
            });
            for (Cart.Line line : list) {
                LineRow row = rows.computeIfAbsent(line.product().id(), id -> {
                    LineRow created = new LineRow();
                    add(created, "h 60!");
                    return created;
                });
                row.show(line);
            }
            revalidate();
            repaint();
        }

        /** Settles quantities still being typed. False means one was refused, so the total just changed. */
        boolean takeTyped() {
            boolean ok = true;
            for (LineRow row : new ArrayList<>(rows.values())) {
                ok &= row.typed();
            }
            return ok;
        }

        void reveal(int productId) {
            LineRow row = rows.get(productId);
            if (row != null) {
                row.flash();
                SwingUtilities.invokeLater(() -> row.scrollRectToVisible(new Rectangle(0, 0, row.getWidth(), row.getHeight())));
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (rows.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smoothText(g2);
                g2.setFont(Theme.text(15));
                g2.setColor(Theme.MUTED);
                String text = products.isEmpty() ? "There are no products yet. An admin can add them on the Products page."
                        : "Nothing added yet. Search above" + (quick.isVisible() ? " or pick a product below." : ".");
                g2.drawString(text, (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2, Math.max(40, getHeight() / 2));
                g2.dispose();
            }
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getPreferredSize().height < getParent().getHeight();
        }
    }

    private final class LineRow extends JPanel {

        private Product product;
        private int quantity;
        /** The last quantity that was confirmed, to go back to when a typed one is refused. */
        private int settled;
        private boolean typing;
        private double glow;
        private final JLabel name = Widgets.label("", Theme.text(16), Theme.INK);
        private final JLabel each = Widgets.label("", Theme.text(15), Theme.MUTED);
        private final JLabel sum = Widgets.label("", Theme.strong(16.5f), Theme.INK);
        private final JTextField count = new JTextField();

        LineRow() {
            super(new MigLayout("insets 0 14 0 6, gap 0", "[grow, 60::][80!][24!][106!][100!][44!]", "[grow, center]"));
            setOpaque(false);
            JPanel stepper = new Widgets.Card(new MigLayout("insets 1, gap 0", "[33!][38!][33!]", "[34!]"), 14);
            JButton less = Widgets.quiet("", Icons.MINUS.at(17), "One less");
            JButton more = Widgets.quiet("", Icons.PLUS.at(17), "One more");
            less.addActionListener(e -> setQuantity(product, quantity - 1));
            more.addActionListener(e -> setQuantity(product, quantity + 1));
            count.setHorizontalAlignment(SwingConstants.CENTER);
            count.setFont(Theme.strong(15));
            count.putClientProperty(FlatClientProperties.STYLE, "borderWidth: 0; focusWidth: 0; innerFocusWidth: 0;"
                    + "margin: 0,0,0,0; borderColor: #ffffff; focusedBorderColor: #ffffff; focusedBackground: #EEF0F2; arc: 6");
            count.getAccessibleContext().setAccessibleName("Quantity");
            count.putClientProperty(FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY,
                    FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY_ALWAYS);
            Widgets.limit(count, 5, "\\d*");
            Widgets.onChange(count, () -> SwingUtilities.invokeLater(this::typingNow));
            count.addActionListener(e -> {
                typed();
                search.requestFocusInWindow();
            });
            count.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    typed();
                }
            });
            stepper.add(less, "grow");
            stepper.add(count, "grow");
            stepper.add(more, "grow");
            JButton remove = Widgets.quiet("", Icons.CLOSE.at(17), "Remove from the sale");
            remove.setForeground(Theme.MUTED);
            remove.addActionListener(e -> {
                setQuantity(product, 0);
                search.requestFocusInWindow();
            });
            each.setHorizontalAlignment(SwingConstants.RIGHT);
            sum.setHorizontalAlignment(SwingConstants.RIGHT);
            add(name, "growx");
            add(each, "growx");
            add(new JLabel());
            add(stepper);
            add(sum, "growx");
            add(remove, "w 34!, h 34!, align right");
        }

        void show(Cart.Line line) {
            product = line.product();
            quantity = line.quantity();
            name.setText(product.name());
            each.setText(Money.number(product.price()));
            if (!typing) {
                settled = quantity;
                if (!count.getText().equals(String.valueOf(quantity))) {
                    count.setText(String.valueOf(quantity));
                }
            }
            sum.setText(Money.number(line.total()));
        }

        private int wanted() {
            return count.getText().isEmpty() ? -1 : Integer.parseInt(count.getText());
        }

        /** Keeps the total right while a quantity is typed, so nobody takes payment for an old total. */
        private void typingNow() {
            int wanted = wanted();
            if (wanted != quantity && wanted > 0 && wanted <= product.quantity() && cart.quantityOf(product.id()) > 0) {
                typing = true;
                setQuantity(product, wanted);
            }
        }

        /** Called when typing ends. Returns false when there isn't enough stock. */
        private boolean typed() {
            typing = false;
            if (cart.quantityOf(product.id()) == 0) {
                return true;
            }
            int wanted = wanted();
            boolean ok = wanted <= product.quantity();
            if (!ok) {
                setQuantity(product, wanted);
            }
            int result = ok && wanted >= 0 ? wanted : settled;
            count.setText(String.valueOf(result));
            setQuantity(product, result);
            return ok;
        }

        void flash() {
            Motion.run(700, t -> {
                glow = 1 - t;
                repaint();
            }, null);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (glow > 0) {
                g2.setColor(new Color(0xE4, 0xE8, 0xEB, (int) (255 * glow)));
                g2.fillRoundRect(0, 1, getWidth(), getHeight() - 2, 16, 16);
            }
            g2.setColor(Theme.SOFT);
            g2.drawLine(14, getHeight() - 1, getWidth() - 10, getHeight() - 1);
            g2.dispose();
        }
    }

    /** A tile that adds one of a popular product. */
    private final class QuickButton extends Tile {

        QuickButton(Product p) {
            super(p.name(), Money.number(p.price()), b -> addToCart(products.stream()
                    .filter(now -> now.id() == p.id()).findFirst().orElse(p)));
        }
    }

    private abstract static class Tile extends JButton {

        private final String top;
        private final String bottom;

        Tile(String top, String bottom, Consumer<AbstractButton> action) {
            putClientProperty(FlatClientProperties.STYLE, "background: #ffffff; borderColor: #DFE2E5; hoverBackground: #F6F7F8;"
                    + "pressedBackground: #E9EBED; arc: 10; margin: 0,0,0,0; minimumWidth: 0");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(false);
            this.top = top;
            this.bottom = bottom;
            getAccessibleContext().setAccessibleName("Add " + top);
            addActionListener(e -> action.accept(this));
        }

        /** Long names use a second line, and only then end in dots. */
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smoothText(g2);
            g2.setColor(Theme.INK);
            g2.setFont(Theme.text(13.5f));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int room = getWidth() - 24;
            String first = top;
            String rest = "";
            while (fm.stringWidth(first) > room && first.contains(" ")) {
                int cut = first.lastIndexOf(' ');
                rest = first.substring(cut + 1) + (rest.isEmpty() ? "" : " " + rest);
                first = first.substring(0, cut);
            }
            g2.drawString(SwingUtilities.layoutCompoundLabel(this, fm, first, null, 0, 0, 0, 0,
                    new Rectangle(room, 20), new Rectangle(), new Rectangle(), 0), 12, 23);
            g2.drawString(SwingUtilities.layoutCompoundLabel(this, fm, rest, null, 0, 0, 0, 0,
                    new Rectangle(room, 20), new Rectangle(), new Rectangle(), 0), 12, 41);
            g2.setFont(Theme.strong(15));
            g2.drawString(bottom, 12, getHeight() - 12);
            g2.dispose();
        }
    }

    private static final class ProductLook extends JPanel implements ListCellRenderer<Product> {

        private final JLabel number = Widgets.label("", Theme.text(14), Theme.MUTED);
        private final JLabel name = Widgets.label("", Theme.text(15), Theme.INK);
        private final JLabel stock = Widgets.label("", Theme.text(14), Theme.MUTED);
        private final JLabel price = Widgets.label("", Theme.strong(15), Theme.INK);

        ProductLook() {
            super(new MigLayout("insets 0 12 0 14, gap 0", "[44!][grow][110!, right][90!, right]", "[42!]"));
            add(number);
            add(name);
            add(stock);
            add(price);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Product> list, Product p, int index,
                boolean selected, boolean focus) {
            number.setText(String.valueOf(p.id()));
            name.setText(p.name());
            stock.setText(p.quantity() == 0 ? "Out of stock" : p.quantity() + " left");
            stock.setForeground(p.quantity() == 0 ? Theme.BAD : p.isLow() ? Theme.WARN : Theme.MUTED);
            price.setText(Money.number(p.price()));
            setBackground(selected ? Theme.SOFT : Theme.SURFACE);
            return this;
        }
    }
}
