package JIAT.Ui;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Dimension;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;

/** A label, an input and room for a message about what to fix. */
final class Field extends JPanel {

    final JComponent input;
    private final JLabel label;
    private final JLabel problem = Widgets.label(" ", Theme.text(12.5f), Theme.BAD);

    private Field(String name, JComponent input) {
        super(new MigLayout("insets 0, gap 0, wrap 1", "[grow, fill]"));
        this.input = input;
        setOpaque(false);
        label = Widgets.label(name, Theme.text(13.5f), Theme.MUTED);
        label.setLabelFor(input);
        input.setFont(Theme.text(15));
        add(label, "gapbottom 4");
        add(input, "h 40!");
        add(problem, "h 18!");
        if (input instanceof JTextField text) {
            Widgets.onChange(text, () -> problem(null));
        }
    }

    static Field text(String name, int maxLength) {
        JTextField field = new JTextField();
        Widgets.limit(field, maxLength, null);
        return new Field(name, field);
    }

    /** Whole numbers only. A minus sign is allowed when asked for. */
    static Field number(String name, boolean minus) {
        JTextField field = new JTextField();
        Widgets.limit(field, 9, minus ? "-?\\d*" : "\\d*");
        return new Field(name, field);
    }

    static Field password(String name) {
        JPasswordField field = new JPasswordField();
        field.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        Widgets.limit(field, 72, null);
        return new Field(name, field);
    }

    static <T> Field choice(String name, JComboBox<T> box) {
        box.setMaximumRowCount(12);
        box.setMinimumSize(new Dimension(80, 40));
        return new Field(name, box);
    }

    Field name(String text) {
        label.setText(text);
        return this;
    }

    Field hint(String text) {
        input.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, text);
        input.repaint();
        return this;
    }

    String get() {
        if (input instanceof JPasswordField password) {
            return new String(password.getPassword());
        }
        return ((JTextField) input).getText().trim();
    }

    /** Blank counts as zero. */
    int getNumber() {
        String text = get();
        return text.isEmpty() || text.equals("-") ? 0 : Integer.parseInt(text);
    }

    void set(String text) {
        ((JTextField) input).setText(text);
        problem(null);
    }

    /** Marks the field and returns false, so checks can be combined. Null clears the mark. */
    boolean problem(String message) {
        problem.setText(message == null ? " " : message);
        input.putClientProperty(FlatClientProperties.OUTLINE, message == null ? null : FlatClientProperties.OUTLINE_ERROR);
        return message == null;
    }

    boolean required(String message) {
        return problem(get().isEmpty() ? message : null);
    }

    boolean email(boolean mayBeBlank) {
        String text = get();
        boolean ok = text.isEmpty() ? mayBeBlank : text.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
        return problem(ok ? null : "Enter an email like name@example.com.");
    }

    boolean phone() {
        String text = get();
        return problem(text.isEmpty() || text.matches("\\+?[0-9 ()-]{7,20}") ? null : "Enter a phone number, or leave it blank.");
    }
}
