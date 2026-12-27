package JIAT.Ui;

import java.awt.Color;
import java.awt.LayoutManager;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/** One screen inside the main window. Most have a white work area and a side panel. */
abstract class Page extends JPanel {

    static final int SIDE = 388;

    /** The white area on the left. */
    final JPanel work;
    /** The grey panel on the right. */
    final JPanel side;

    Page(LayoutManager workLayout, LayoutManager sideLayout) {
        super(new MigLayout("insets 0, gap 0", "[grow, fill]" + (sideLayout == null ? "" : "[" + SIDE + "!, fill]"), "[grow, fill]"));
        setOpaque(true);
        setBackground(Theme.BACK);
        work = new WorkArea(workLayout);
        add(work, sideLayout == null ? "gapright 14" : "");
        side = new JPanel(sideLayout);
        side.setOpaque(false);
        if (sideLayout != null) {
            add(side);
        }
    }

    /** Loads the latest data. Called every time the page is shown. */
    abstract void refresh();

    /** The bottom edge runs off the window, so only the top corners are round. */
    private static final class WorkArea extends Widgets.Card {

        WorkArea(LayoutManager layout) {
            super(layout, 20);
            setForeground(Color.BLACK);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.LINE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight() + 30, 20, 20);
            g2.setColor(Theme.SURFACE);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() + 30, 18, 18);
            g2.dispose();
        }
    }
}
