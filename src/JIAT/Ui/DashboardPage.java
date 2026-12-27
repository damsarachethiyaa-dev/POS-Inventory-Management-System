package JIAT.Ui;

import JIAT.Dao.StatsDao;
import JIAT.Model.Money;
import JIAT.Model.Product;
import java.awt.Color;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;

/** How the shop is doing today and over the last two weeks. */
final class DashboardPage extends Page {

    private static final int DAYS = 14;

    private final JLabel today = Widgets.label(" ", Theme.strong(46), Theme.INK);
    private final JLabel todayNote = Widgets.label(" ", Theme.text(14.5f), Theme.MUTED);
    private final JLabel fortnight = Widgets.label(" ", Theme.strong(24), Theme.INK);
    private final JLabel fortnightNote = Widgets.label(" ", Theme.text(14), Theme.MUTED);
    private final SalesChart chart = new SalesChart();
    private final JPanel best = plain("insets 0, gap 0, wrap 3", "[grow, 60::][right, 90!][right, 100!]");
    private final JPanel low = plain("insets 0 0 0 10, gap 0, wrap 2", "[grow, 60::][right]");
    private final JLabel lowTitle = Widgets.label("Low stock", Theme.strong(20), Theme.INK);

    DashboardPage(Runnable openLowStock) {
        super(new MigLayout("insets 24 28 20 28, gap 0, wrap 1", "[grow, fill]", "[][][grow, fill][][]"),
                new MigLayout("insets 24 26 24 26, gap 0, wrap 1", "[grow, fill]", "[40!][grow, fill][]"));
        work.add(Widgets.label("Dashboard", Theme.strong(26), Theme.INK), "h 40!, gapbottom 14");
        JPanel top = plain("insets 0, gap 0, wrap 2", "[grow][right]");
        top.add(Widgets.label("Sales today", Theme.text(15), Theme.MUTED));
        top.add(Widgets.label("Last " + DAYS + " days", Theme.text(15), Theme.MUTED));
        top.add(today);
        top.add(fortnight, "aligny bottom, gapbottom 8");
        top.add(todayNote);
        top.add(fortnightNote);
        work.add(top, "gapbottom 10");
        work.add(chart, "h 170:260:");
        work.add(Widgets.label("Best sellers", Theme.strong(16), Theme.INK), "gaptop 20, gapbottom 6");
        work.add(best);

        side.add(lowTitle);
        JScrollPane scroll = new JScrollPane(low);
        low.setBackground(Theme.BACK);
        scroll.setBackground(Theme.BACK);
        scroll.getViewport().setBackground(Theme.BACK);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        side.add(scroll, "gaptop 10");
        JButton restock = Widgets.primary("Restock products");
        restock.addActionListener(e -> openLowStock.run());
        side.add(restock, "h 50!, gaptop 14");
    }

    private static JPanel plain(String layout, String columns) {
        JPanel p = new JPanel(new MigLayout(layout, columns));
        p.setBackground(Color.WHITE);
        return p;
    }

    @Override
    void refresh() {
        Async.run(this, () -> StatsDao.dashboard(LocalDate.now(), DAYS), this::show);
    }

    private void show(StatsDao.Dashboard d) {
        today.setText(Money.rupees(d.today().sales()));
        int bills = d.today().bills();
        String compared = d.yesterday().bills() == 0 ? "" : ". Yesterday was " + Money.rupees(d.yesterday().sales());
        todayNote.setText(bills == 0 ? "No bills yet today" + compared : bills + (bills == 1 ? " bill" : " bills") + compared);
        fortnight.setText(Money.rupees(d.sales()));
        long all = d.days().stream().mapToLong(StatsDao.Day::bills).sum();
        fortnightNote.setText(Money.number(all) + (all == 1 ? " bill" : " bills"));
        chart.show(d.days());

        best.removeAll();
        if (d.bestSellers().isEmpty()) {
            best.add(Widgets.label("Products appear here after your first sale.", Theme.text(14.5f), Theme.MUTED), "span 3, h 34!");
        }
        for (StatsDao.Seller s : d.bestSellers()) {
            best.add(Widgets.label(s.name(), Theme.text(14.5f), Theme.INK), "h 32!");
            best.add(Widgets.label(Money.number(s.quantity()) + " sold", Theme.text(14.5f), Theme.MUTED));
            best.add(Widgets.label(Money.rupees(s.sales()), Theme.strong(14.5f), Theme.INK));
        }
        List<Product> products = d.lowStock();
        lowTitle.setText(products.isEmpty() ? "Low stock" : "Low stock (" + products.size() + ")");
        low.removeAll();
        if (products.isEmpty()) {
            JLabel fine = Widgets.label("Nothing is running low.", Theme.text(14.5f), Theme.MUTED);
            fine.setHorizontalAlignment(SwingConstants.LEFT);
            low.add(fine, "span 2");
        }
        for (Product p : products) {
            low.add(Widgets.label(p.name(), Theme.text(14.5f), Theme.INK), "h 38!");
            low.add(Widgets.label(p.quantity() == 0 ? "None left" : p.quantity() + " left",
                    Theme.strong(14.5f), p.quantity() == 0 ? Theme.BAD : Theme.WARN));
        }
        revalidate();
        repaint();
    }
}
