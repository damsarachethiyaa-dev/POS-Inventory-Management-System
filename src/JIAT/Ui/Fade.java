package JIAT.Ui;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Holds one screen at a time and cross-fades to the next. */
final class Fade extends JPanel {

    private BufferedImage old;
    private float alpha;
    private Timer timer;

    Fade() {
        super(new BorderLayout());
    }

    void show(JComponent next) {
        if (timer != null) {
            timer.stop();
        }
        old = isShowing() && getComponentCount() > 0 && getWidth() > 0 ? picture() : null;
        removeAll();
        add(next);
        revalidate();
        repaint();
        if (old != null) {
            alpha = 1;
            timer = Motion.run(170, t -> {
                alpha = (float) (1 - t);
                repaint();
            }, () -> {
                old = null;
                repaint();
            });
        }
    }

    private BufferedImage picture() {
        AffineTransform scale = getGraphicsConfiguration().getDefaultTransform();
        BufferedImage image = getGraphicsConfiguration().createCompatibleImage(
                (int) Math.ceil(getWidth() * scale.getScaleX()), (int) Math.ceil(getHeight() * scale.getScaleY()));
        Graphics2D g = image.createGraphics();
        g.transform(scale);
        BufferedImage keep = old;
        old = null;
        paint(g);
        old = keep;
        g.dispose();
        return image;
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (old != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0, Math.min(1, alpha))));
            g2.drawImage(old, 0, 0, getWidth(), getHeight(), null);
            g2.dispose();
        }
    }
}
