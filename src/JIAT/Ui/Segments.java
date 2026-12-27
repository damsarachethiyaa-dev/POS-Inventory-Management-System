package JIAT.Ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.Timer;

/** A row of choices where the white marker slides to the chosen one. */
final class Segments extends JPanel {

    private final JToggleButton[] buttons;
    private double marker;
    private Timer timer;
    private int selected;

    Segments(Consumer<String> changed, String... choices) {
        super(new GridLayout(1, choices.length));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        ButtonGroup group = new ButtonGroup();
        buttons = new JToggleButton[choices.length];
        for (int i = 0; i < choices.length; i++) {
            int index = i;
            JToggleButton b = new JToggleButton(choices[i], i == 0);
            b.setContentAreaFilled(false);
            b.setBorder(BorderFactory.createEmptyBorder(9, 4, 10, 4));
            b.setFont(i == 0 ? Theme.strong(15) : Theme.text(15));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addItemListener(e -> {
                if (b.isSelected()) {
                    selected = index;
                    slide(index);
                    changed.accept(choices[index]);
                }
                b.setFont(b.isSelected() ? Theme.strong(15) : Theme.text(15));
            });
            group.add(b);
            add(b);
            buttons[i] = b;
        }
    }

    void select(int index) {
        buttons[index].setSelected(true);
    }

    int selected() {
        return selected;
    }

    private void slide(int to) {
        if (timer != null) {
            timer.stop();
        }
        double from = marker;
        timer = Motion.run(180, t -> {
            marker = from + (to - from) * t;
            repaint();
        }, null);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0xDFE2E6));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        double w = (getWidth() - 8) / (double) buttons.length;
        g2.translate(4 + marker * w, 4);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, (int) w, getHeight() - 8, 12, 12);
        g2.dispose();
    }
}
