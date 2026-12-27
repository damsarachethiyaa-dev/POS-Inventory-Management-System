package JIAT.Common;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.TableModel;

/**
 * Small helpers shared by the management screens.
 */
public final class FormUtils {

    private FormUtils() {
    }

    /** Sets the window title and icon, and keeps the window inside the screen. */
    public static void setupWindow(JFrame frame, String title) {
        frame.setTitle("POS - " + title);
        java.net.URL icon = FormUtils.class.getResource("/JIAT/Images/box.png");
        if (icon != null) {
            frame.setIconImage(new ImageIcon(icon).getImage());
        }

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension size = frame.getSize();
        if (size.width > screen.width || size.height > screen.height) {
            JScrollPane scroll = new JScrollPane(frame.getContentPane());
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            scroll.getHorizontalScrollBar().setUnitIncrement(16);
            frame.setContentPane(scroll);
            frame.setSize(Math.min(size.width, screen.width), Math.min(size.height, screen.height));
        }
        frame.setLocationRelativeTo(null);

        if (frame.isUndecorated()) {
            makeDraggable(frame);
        }
    }

    /**
     * Windows without a title bar are moved by dragging any empty area or label.
     * Buttons, text fields and tables keep their own mouse behaviour.
     */
    private static void makeDraggable(JFrame frame) {
        MouseAdapter mover = new MouseAdapter() {
            private Point grab;

            @Override
            public void mousePressed(MouseEvent e) {
                grab = null;
                if (SwingUtilities.isLeftMouseButton(e)) {
                    Point origin = frame.getLocation();
                    grab = new Point(e.getXOnScreen() - origin.x, e.getYOnScreen() - origin.y);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (grab != null) {
                    frame.setLocation(e.getXOnScreen() - grab.x, e.getYOnScreen() - grab.y);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                grab = null;
            }
        };
        frame.getContentPane().addMouseListener(mover);
        frame.getContentPane().addMouseMotionListener(mover);
    }

    /** Relative column widths, so short values such as IDs do not waste space. */
    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Stops cells being edited in place; the tables are only for selecting rows. */
    public static void makeReadOnly(JTable... tables) {
        for (JTable table : tables) {
            table.setDefaultEditor(Object.class, null);
        }
    }

    /** Cell text, or an empty string when the database column was NULL. */
    public static String cell(TableModel model, int row, int column) {
        Object value = model.getValueAt(row, column);
        return value == null ? "" : value.toString();
    }

    /** Parses a whole number of zero or more; returns -1 when the text is not valid. */
    public static int parseWholeNumber(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            return value < 0 ? -1 : value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
