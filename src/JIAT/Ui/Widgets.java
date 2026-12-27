package JIAT.Ui;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import net.miginfocom.swing.MigLayout;

/** Buttons, labels and small helpers that keep every screen looking the same. */
final class Widgets {

    private Widgets() {
    }

    static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    static JButton primary(String text) {
        return button(text, "background: #111111; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 1;"
                + "hoverBackground: #333333; pressedBackground: #000000; focusedBackground: #111111; focusColor: #ffffff;"
                + "disabledBackground: #D5D8DB; disabledText: #7A8086; margin: 9,18,9,18", Theme.strong(14));
    }

    static JButton secondary(String text) {
        return button(text, "background: #ffffff; borderColor: #CFD3D7; hoverBackground: #F6F7F8;"
                + "pressedBackground: #E9EBED; focusedBackground: #ffffff; margin: 8,16,8,16;"
                + "disabledBackground: #F6F7F8", Theme.text(14));
    }

    static JButton danger(String text) {
        JButton b = secondary(text);
        b.setForeground(Theme.BAD);
        return b;
    }

    /** A button without a frame until the pointer is over it. */
    static JButton quiet(String text, Icon icon, String help) {
        JButton b = new JButton(text, icon);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        b.putClientProperty(FlatClientProperties.STYLE, "toolbar.hoverBackground: #E4E7EA; toolbar.pressedBackground: #D9DDE0");
        b.setToolTipText(help);
        b.getAccessibleContext().setAccessibleName(help);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JButton button(String text, String style, Font font) {
        JButton b = new JButton(text);
        b.putClientProperty(FlatClientProperties.STYLE, style);
        b.setFont(font);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JTextField search(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Icons.SEARCH.at(18));
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        field.getAccessibleContext().setAccessibleName(placeholder);
        return field;
    }

    static void onChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }

    /** Stops typing at a length, and optionally accepts only text matching a pattern. */
    static void limit(JTextComponent field, int length, String allowed) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet a) throws BadLocationException {
                replace(fb, offset, 0, text, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int removed, String text, AttributeSet a)
                    throws BadLocationException {
                String now = fb.getDocument().getText(0, fb.getDocument().getLength());
                String added = text == null ? "" : text;
                String next = now.substring(0, offset) + added + now.substring(offset + removed);
                if (next.length() <= length && (allowed == null || next.matches(allowed))) {
                    super.replace(fb, offset, removed, added, a);
                }
            }
        });
    }

    static void onKey(JComponent c, int scope, String key, Runnable action) {
        c.getInputMap(scope).put(KeyStroke.getKeyStroke(key), key);
        c.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                action.run();
            }
        });
    }

    /** A dialog with the app's look. The caller packs in the content and shows it with open(). */
    static JDialog dialog(Component where, String title, JComponent content) {
        Window owner = SwingUtilities.getWindowAncestor(where);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.getRootPane().putClientProperty(FlatClientProperties.TITLE_BAR_BACKGROUND, Theme.SURFACE);
        dialog.getRootPane().putClientProperty(FlatClientProperties.TITLE_BAR_SHOW_ICON, false);
        content.setBackground(Theme.SURFACE);
        content.setOpaque(true);
        dialog.setContentPane(content);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        return dialog;
    }

    static void open(JDialog dialog) {
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(dialog.getOwner());
        dialog.setVisible(true);
    }

    /** Asks before something that can't be undone. The safe choice has the focus. */
    static boolean confirm(Component where, String question, String detail, String action) {
        boolean[] yes = {false};
        JPanel p = new JPanel(new MigLayout("insets 6 26 22 26, wrap 1, gap 0", "[400!, fill]"));
        JDialog dialog = dialog(where, "", p);
        JButton ok = danger(action);
        JButton no = primary("Go back");
        ok.addActionListener(e -> {
            yes[0] = true;
            dialog.dispose();
        });
        no.addActionListener(e -> dialog.dispose());
        p.add(label(question, Theme.strong(19), Theme.INK));
        p.add(wrapped(detail, 400), "gaptop 8");
        JPanel buttons = new JPanel(new MigLayout("insets 0", "push[][]"));
        buttons.setOpaque(false);
        buttons.add(ok);
        buttons.add(no);
        p.add(buttons, "gaptop 24");
        dialog.getRootPane().setDefaultButton(no);
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                no.requestFocusInWindow();
            }
        });
        open(dialog);
        return yes[0];
    }

    static JLabel wrapped(String text, int width) {
        return label("<html><div style='width:" + (int) (width * 0.75) + "px'>"
                + text.replace("&", "&amp;").replace("<", "&lt;") + "</div></html>", Theme.text(14), Theme.MUTED);
    }

    /** A white area with rounded corners and a thin edge. */
    static class Card extends JPanel {

        private final int arc;

        Card(java.awt.LayoutManager layout, int arc) {
            super(layout);
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.LINE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.setColor(Theme.SURFACE);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, arc - 2, arc - 2);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
