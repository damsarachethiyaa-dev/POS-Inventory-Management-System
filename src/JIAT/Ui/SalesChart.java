package JIAT.Ui;

import JIAT.Dao.StatsDao;
import JIAT.Model.Money;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;
import javax.swing.Timer;

/** One bar per day. Point at a day to read its exact figures. */
final class SalesChart extends JPanel {

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH);
    private static final int LEFT = 64;
    private static final int BOTTOM = 28;
    private static final int TOP = 46;

    private List<StatsDao.Day> days = List.of();
    private int hover = -1;
    private double grown = 1;
    private Timer timer;

    SalesChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(500, 260));
        setFont(Theme.text(12.5f));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                double slot = slot();
                int now = e.getX() < LEFT || days.isEmpty() ? -1 : (int) ((e.getX() - LEFT) / slot);
                now = now >= days.size() ? -1 : now;
                if (now != hover) {
                    hover = now;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void show(List<StatsDao.Day> newDays) {
        if (newDays.equals(days)) {
            return;
        }
        days = newDays;
        StringBuilder text = new StringBuilder("Sales for each day. ");
        days.forEach(d -> text.append(d.date().format(SHORT)).append(' ').append(Money.rupees(d.sales())).append(". "));
        getAccessibleContext().setAccessibleName(text.toString());
        if (timer != null) {
            timer.stop();
        }
        timer = Motion.run(450, t -> {
            grown = t;
            repaint();
        }, null);
    }

    private double slot() {
        return (getWidth() - LEFT) / (double) Math.max(1, days.size());
    }

    /** A round step so the scale reads 0, 5,000, 10,000 and not 0, 4,155, 8,310. */
    static long step(long max, int lines) {
        double rough = Math.max(1, max) / (double) lines;
        double power = Math.pow(10, Math.floor(Math.log10(rough)));
        for (double nice : new double[]{1, 2, 2.5, 5, 10}) {
            if (nice * power >= rough && nice * power == Math.rint(nice * power)) {
                return (long) (nice * power);
            }
        }
        return (long) Math.ceil(rough);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (days.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smoothText(g2);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int bottom = getHeight() - BOTTOM;
        int height = bottom - TOP;
        long max = days.stream().mapToLong(StatsDao.Day::sales).max().orElse(0);
        long step = step(max, 4);
        long top = Math.max(step, (max + step - 1) / step * step);
        FontMetrics fm = g2.getFontMetrics();

        for (long v = 0; v <= top && max > 0; v += step) {
            int y = bottom - (int) (height * v / (double) top);
            g2.setColor(v == 0 ? Theme.LINE.darker() : Theme.SOFT);
            g2.drawLine(LEFT, y, getWidth(), y);
            g2.setColor(Theme.MUTED);
            String label = Money.number(v);
            g2.drawString(label, LEFT - 12 - fm.stringWidth(label), y + 4);
        }
        double slot = slot();
        double width = Math.min(34, slot * 0.62);
        int every = slot < 48 ? slot < 26 ? 4 : 2 : 1;
        for (int i = 0; i < days.size(); i++) {
            StatsDao.Day day = days.get(i);
            double x = LEFT + slot * i + (slot - width) / 2;
            double h = max == 0 ? 0 : height * grown * day.sales() / top;
            g2.setColor(hover < 0 || hover == i ? Theme.INK : new java.awt.Color(0xB9BEC3));
            if (h > 0) {
                g2.fill(bar(x, bottom - h, width, h));
            }
            if ((days.size() - 1 - i) % every == 0) {
                boolean today = i == days.size() - 1;
                String label = today ? "Today" : day.date().format(SHORT);
                g2.setColor(today || hover == i ? Theme.INK : Theme.MUTED);
                g2.drawString(label, (float) Math.min(getWidth() - fm.stringWidth(label), x + (width - fm.stringWidth(label)) / 2), getHeight() - 7);
            }
        }
        if (max == 0) {
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.text(15));
            String text = "No sales in these two weeks yet.";
            g2.drawString(text, LEFT + (getWidth() - LEFT - g2.getFontMetrics().stringWidth(text)) / 2, TOP + height / 2);
            g2.setColor(Theme.LINE);
            g2.drawLine(LEFT, bottom, getWidth(), bottom);
        }
        if (hover >= 0) {
            tip(g2, days.get(hover), LEFT + slot * hover + slot / 2);
        }
        g2.dispose();
    }

    private void tip(Graphics2D g2, StatsDao.Day day, double centre) {
        String first = day.date().format(LONG);
        String second = Money.rupees(day.sales()) + " from " + day.bills() + (day.bills() == 1 ? " bill" : " bills");
        g2.setFont(Theme.strong(13));
        int w = Math.max(g2.getFontMetrics(Theme.text(12.5f)).stringWidth(first), g2.getFontMetrics().stringWidth(second)) + 24;
        int x = (int) Math.max(LEFT, Math.min(getWidth() - w, centre - w / 2.0));
        g2.setColor(Theme.INK);
        g2.fillRoundRect(x, 0, w, 44, 12, 12);
        g2.setColor(java.awt.Color.WHITE);
        g2.drawString(second, x + 12, 36);
        g2.setFont(Theme.text(12.5f));
        g2.setColor(new java.awt.Color(0xC9CDD1));
        g2.drawString(first, x + 12, 18);
    }

    /** Round at the top, square on the line. */
    private static Path2D bar(double x, double y, double w, double h) {
        double r = Math.min(4, h);
        Path2D p = new Path2D.Double();
        p.moveTo(x, y + h);
        p.lineTo(x, y + r);
        p.quadTo(x, y, x + r, y);
        p.lineTo(x + w - r, y);
        p.quadTo(x + w, y, x + w, y + r);
        p.lineTo(x + w, y + h);
        p.closePath();
        return p;
    }
}
