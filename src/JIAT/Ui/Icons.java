package JIAT.Ui;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.Icon;

/** Line icons drawn in code on a 24 x 24 grid, so they stay sharp on any display. */
enum Icons {

    SELL(line(3, 4, 5, 4, 7.2, 15, 17.8, 15, 20, 7, 6, 7), circle(9, 19, 1.4), circle(16.5, 19, 1.4)),
    DASHBOARD(line(4, 19, 4, 12), line(10, 19, 10, 5), line(16, 19, 16, 9), line(3, 21, 21, 21)),
    ORDERS(closed(6, 3, 18, 3, 18, 21, 15, 19, 12, 21, 9, 19, 6, 21), line(9, 8, 15, 8), line(9, 12, 15, 12)),
    PRODUCTS(closed(4, 8, 12, 4, 20, 8, 20, 16, 12, 20, 4, 16), line(4, 8, 12, 12, 20, 8), line(12, 12, 12, 20)),
    CATEGORIES(box(4, 4, 7), box(13, 4, 7), box(4, 13, 7), box(13, 13, 7)),
    CUSTOMERS(circle(12, 8, 4), arc(4, 14, 16, 13)),
    STAFF(circle(9, 8, 3.5), arc(2.5, 14, 13, 12), new Arc2D.Double(12.5, 4.7, 6.6, 6.6, -80, 160, Arc2D.OPEN),
            new Arc2D.Double(12, 14.4, 9.5, 11, 5, 65, Arc2D.OPEN)),
    SIGN_OUT(line(10, 4, 5, 4, 5, 20, 10, 20), line(10, 12, 20, 12), line(16, 8, 20, 12, 16, 16)),
    SEARCH(circle(10.5, 10.5, 6), line(15, 15, 20, 20)),
    CLOSE(line(6, 6, 18, 18), line(18, 6, 6, 18)),
    CHECK(line(5, 12.5, 10, 17.5, 19, 7)),
    DOWN(line(7, 10, 12, 15, 17, 10)),
    PLUS(line(12, 6, 12, 18), line(6, 12, 18, 12)),
    MINUS(line(6, 12, 18, 12)),
    BACKSPACE(closed(9, 6, 21, 6, 21, 18, 9, 18, 3, 12), line(12, 9.5, 17, 14.5), line(17, 9.5, 12, 14.5));

    private final List<Shape> shapes;

    Icons(Shape... shapes) {
        this.shapes = List.of(shapes);
    }

    /** The icon takes the text colour of whatever it sits on. */
    Icon at(int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setColor(c.isEnabled() ? c.getForeground() : Theme.LINE.darker());
                g2.translate(x, y);
                double scale = size / 24.0;
                g2.scale(scale, scale);
                g2.setStroke(new BasicStroke((float) (1.45 / scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                shapes.forEach(g2::draw);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    private static Path2D line(double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) {
            path.lineTo(p[i], p[i + 1]);
        }
        return path;
    }

    private static Path2D closed(double... p) {
        Path2D path = line(p);
        path.closePath();
        return path;
    }

    private static Shape circle(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    private static Shape box(double x, double y, double size) {
        return new RoundRectangle2D.Double(x, y, size, size, 2, 2);
    }

    private static Shape arc(double x, double y, double w, double h) {
        return new Arc2D.Double(x, y, w, h, 5, 170, Arc2D.OPEN);
    }
}
