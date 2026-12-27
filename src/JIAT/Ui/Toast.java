package JIAT.Ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** A short message at the bottom of the window that goes away by itself. */
final class Toast extends JLabel {

    private static Toast current;
    private float alpha;
    private Timer timer;

    private Toast(String message) {
        super(message, CENTER);
        setForeground(Color.WHITE);
        setFont(Theme.text(14));
        setBorder(BorderFactory.createEmptyBorder(11, 20, 12, 20));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                remove();
            }
        });
    }

    static void show(Component where, String message) {
        JRootPane root = SwingUtilities.getRootPane(where);
        if (root == null) {
            return;
        }
        if (current != null) {
            current.remove();
        }
        Toast toast = new Toast(message);
        current = toast;
        JLayeredPane layers = root.getLayeredPane();
        Dimension size = toast.getPreferredSize();
        int width = Math.min(size.width + 10, layers.getWidth() - 80);
        int height = size.height;
        if (size.width > width) {
            toast.setText("<html><div style='text-align:center'>" + escape(message) + "</div></html>");
            height = size.height * (size.width / width + 1) - 23 * (size.width / width);
        }
        int x = (layers.getWidth() - width) / 2;
        int y = layers.getHeight() - height - 34;
        int tall = height;
        layers.add(toast, JLayeredPane.POPUP_LAYER);
        toast.timer = Motion.run(200, t -> {
            toast.alpha = (float) t;
            toast.setBounds(x, y + (int) (12 * (1 - t)), width, tall);
        }, () -> {
            toast.timer = new Timer(2200 + message.length() * 45, e -> toast.fadeOut());
            toast.timer.setRepeats(false);
            toast.timer.start();
        });
    }

    private void fadeOut() {
        timer = Motion.run(250, t -> {
            alpha = (float) (1 - t);
            repaint();
        }, this::remove);
    }

    private void remove() {
        if (timer != null) {
            timer.stop();
        }
        if (getParent() != null) {
            JLayeredPane layers = (JLayeredPane) getParent();
            layers.remove(this);
            layers.repaint(getBounds());
        }
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0, Math.min(1, alpha))));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.INK);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        super.paint(g2);
        g2.dispose();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;");
    }
}
