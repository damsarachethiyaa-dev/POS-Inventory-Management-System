package JIAT.Ui;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JRootPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import net.miginfocom.swing.MigLayout;

/** Results that appear under a search field. Arrow keys move, Enter picks, Esc closes. */
final class SearchList<T> {

    private final JTextField field;
    private final Function<String, List<T>> search;
    private final Consumer<T> picked;
    private final DefaultListModel<T> model = new DefaultListModel<>();
    private final JList<T> list = new JList<>(model);
    private final Widgets.Card box = new Widgets.Card(new MigLayout("insets 6, gap 0", "[grow, fill]", "[grow, fill]"), 14);

    SearchList(JTextField field, ListCellRenderer<T> look, Function<String, List<T>> search, Consumer<T> picked) {
        this.field = field;
        this.search = search;
        this.picked = picked;
        list.setCellRenderer(look);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFocusable(false);
        list.setBorder(BorderFactory.createEmptyBorder());
        box.add(list);
        Widgets.onChange(field, () -> SwingUtilities.invokeLater(this::update));
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_DOWN -> move(1, e);
                    case KeyEvent.VK_UP -> move(-1, e);
                    case KeyEvent.VK_ENTER -> {
                        e.consume();
                        // Look again now, in case Enter came right after the last letter (a scanner does this).
                        update();
                        pick();
                    }
                    case KeyEvent.VK_ESCAPE -> {
                        e.consume();
                        field.setText("");
                    }
                    default -> {
                    }
                }
            }
        });
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                hide();
            }

            @Override
            public void focusGained(FocusEvent e) {
                update();
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                list.setSelectedIndex(list.locationToIndex(e.getPoint()));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pick();
            }
        };
        list.addMouseListener(mouse);
        list.addMouseMotionListener(mouse);
    }

    private void move(int by, KeyEvent e) {
        if (!model.isEmpty()) {
            e.consume();
            list.setSelectedIndex(Math.floorMod(list.getSelectedIndex() + by, model.size()));
        }
    }

    private void pick() {
        T value = list.getSelectedValue();
        if (value != null) {
            field.setText("");
            hide();
            picked.accept(value);
        }
    }

    void update() {
        String text = field.getText().trim();
        List<T> found = text.isEmpty() ? List.of() : search.apply(text);
        T before = list.getSelectedValue();
        model.clear();
        found.forEach(model::addElement);
        list.setSelectedIndex(Math.max(0, model.indexOf(before)));
        JRootPane root = SwingUtilities.getRootPane(field);
        if (found.isEmpty() || root == null) {
            hide();
            return;
        }
        JLayeredPane layers = root.getLayeredPane();
        if (box.getParent() == null) {
            layers.add(box, JLayeredPane.MODAL_LAYER);
        }
        Point at = SwingUtilities.convertPoint(field, 0, field.getHeight() + 4, layers);
        box.setBounds(at.x, at.y, field.getWidth(), box.getPreferredSize().height);
        box.revalidate();
        box.repaint();
    }

    private void hide() {
        model.clear();
        Component parent = box.getParent();
        if (parent != null) {
            box.getParent().remove(box);
            parent.repaint(box.getX(), box.getY(), box.getWidth(), box.getHeight());
        }
    }

    boolean isOpen() {
        return box.getParent() != null;
    }
}
