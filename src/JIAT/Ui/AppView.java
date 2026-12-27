package JIAT.Ui;

import JIAT.Model.User;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;

/** The signed-in app: pages on the left edge, the open page on the right. */
final class AppView extends JPanel {

    private static final int WIDE = 212;
    private static final int NARROW = 68;

    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, JToggleButton> items = new LinkedHashMap<>();
    private final Fade content = new Fade();
    private final Nav nav = new Nav();
    private final JLabel person;
    private final SellPage sell;
    private String open = "";
    private boolean narrow;

    AppView(User user, Runnable signOut) {
        super(new MigLayout("insets 4 0 0 0, gap 0", "[][grow, fill]", "[grow, fill]"));
        setBackground(Theme.BACK);
        sell = new SellPage(user);
        ProductsPage products = new ProductsPage();
        page("Sell", Icons.SELL, sell);
        if (user.isAdmin()) {
            page("Dashboard", Icons.DASHBOARD, new DashboardPage(() -> {
                products.showLowStock();
                items.get("Products").setSelected(true);
            }));
        }
        page("Orders", Icons.ORDERS, new OrdersPage(user));
        if (user.isAdmin()) {
            page("Products", Icons.PRODUCTS, products);
            page("Categories", Icons.CATEGORIES, new CategoriesPage());
        }
        page("Customers", Icons.CUSTOMERS, new CustomersPage(user));
        if (user.isAdmin()) {
            page("Staff", Icons.STAFF, new StaffPage(user));
        }
        person = new JLabel("<html>" + user.name().replace("&", "&amp;").replace("<", "&lt;")
                + "<br><font color='#5F6368'>" + (user.isAdmin() ? "Admin" : "Cashier") + "</font></html>");
        person.setFont(Theme.text(13.5f));
        JButton out = Widgets.quiet("", Icons.SIGN_OUT.at(20), "Sign out");
        out.addActionListener(e -> {
            if (mayLeave("Sign out")) {
                signOut.run();
            }
        });
        nav.add(new JLabel(), "span 2, pushy");
        nav.add(person, "gapleft 12, wmin 0");
        nav.add(out, "w 40!, h 40!, gapright 2");
        add(nav, "w " + WIDE + "!");
        add(content);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                setNarrow(getWidth() < 1240);
            }
        });
        items.get("Sell").setSelected(true);
    }

    boolean mayClose() {
        return mayLeave("Close the app");
    }

    private boolean mayLeave(String action) {
        return !sell.hasSale() || Widgets.confirm(this, action + " now?",
                "The sale you started hasn't been saved and will be lost.", action);
    }

    private void page(String name, Icons icon, Page page) {
        JToggleButton b = new JToggleButton(name, icon.at(20));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIconTextGap(14);
        b.setContentAreaFilled(false);
        b.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 8));
        b.setFont(Theme.text(15));
        b.setForeground(new Color(0x33373B));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setRolloverEnabled(true);
        b.addItemListener(e -> {
            b.setFont(b.isSelected() ? Theme.strong(15) : Theme.text(15));
            if (b.isSelected()) {
                go(name);
            }
        });
        nav.group.add(b);
        nav.add(b, "h 42!, span 2, growx");
        items.put(name, b);
        pages.put(name, page);
        int number = pages.size();
        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "ctrl " + number, () -> b.setSelected(true));
    }

    /** For tests and for buttons that lead to another page. */
    Page go(String name) {
        Page page = pages.get(name);
        if (!open.equals(name)) {
            open = name;
            nav.slideTo(items.get(name));
            items.get(name).setSelected(true);
            content.show(page);
            page.refresh();
        }
        return page;
    }

    private void setNarrow(boolean now) {
        if (narrow == now) {
            return;
        }
        narrow = now;
        items.forEach((name, b) -> {
            b.setText(narrow ? "" : name);
            b.setToolTipText(narrow ? name : null);
            b.getAccessibleContext().setAccessibleName(name);
        });
        person.setVisible(!narrow);
        ((MigLayout) getLayout()).setComponentConstraints(nav, "w " + (narrow ? NARROW : WIDE) + "!");
        revalidate();
    }

    /** Draws the white marker behind the open page's name, and slides it when the page changes. */
    private static final class Nav extends JPanel {

        private final ButtonGroup group = new ButtonGroup();
        private JToggleButton target;
        private double y = -1;
        private Timer timer;

        Nav() {
            super(new MigLayout("insets 6 10 14 10, gap 0 3, wrap 2, hidemode 3", "[grow, fill][]"));
            setOpaque(false);
        }

        void slideTo(JToggleButton to) {
            target = to;
            if (timer != null) {
                timer.stop();
            }
            if (y < 0 || !isShowing()) {
                return;
            }
            double from = y;
            timer = Motion.run(200, t -> {
                y = from + (to.getY() - from) * t;
                repaint();
            }, null);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (target == null) {
                return;
            }
            if (timer == null || !timer.isRunning()) {
                y = target.getY();
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(target.getX(), y);
            g2.setColor(Theme.LINE);
            g2.fillRoundRect(0, 1, target.getWidth(), target.getHeight(), 14, 14);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, target.getWidth(), target.getHeight(), 14, 14);
            g2.setColor(Theme.INK);
            g2.fillRoundRect(0, target.getHeight() / 2 - 9, 3, 18, 3, 3);
            g2.dispose();
        }
    }
}
