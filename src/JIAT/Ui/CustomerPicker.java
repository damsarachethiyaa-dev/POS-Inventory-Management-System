package JIAT.Ui;

import JIAT.Dao.CustomerDao;
import JIAT.Model.Customer;
import java.awt.Component;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;

/** Finds a customer for the sale, or adds a new one without leaving the till. */
final class CustomerPicker {

    private final Component where;
    private final Consumer<Customer> chosen;
    private final DefaultListModel<Customer> model = new DefaultListModel<>();
    private final JList<Customer> list = new JList<>(model);
    private final JTextField search = Widgets.search("Name or phone number");
    private final JPanel panel = new JPanel(new MigLayout("insets 4 24 22 24, wrap 1, gap 0, hidemode 3", "[420!, fill]"));
    private final JPanel form = new JPanel(new MigLayout("insets 0, wrap 1, gap 0", "[grow, fill]"));
    private final Field name = Field.text("Name", 50);
    private final Field mobile = Field.text("Phone (optional)", 20);
    private final JButton add = Widgets.secondary("New customer");
    private final JButton use = Widgets.primary("Use this customer");
    private final JDialog dialog;
    private List<Customer> all = new ArrayList<>();

    CustomerPicker(Component where, Consumer<Customer> chosen) {
        this.where = where;
        this.chosen = chosen;
        dialog = Widgets.dialog(where, "", panel);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean selected, boolean focus) {
                Customer c = (Customer) value;
                super.getListCellRendererComponent(l, c.mobile().isEmpty() ? c.name() : c.name() + "   " + c.mobile(),
                        index, selected, false);
                setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 11, 12));
                setFont(selected ? Theme.strong(15) : Theme.text(15));
                return this;
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    use.doClick();
                }
            }
        });
        search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int step = e.getKeyCode() == KeyEvent.VK_DOWN ? 1 : e.getKeyCode() == KeyEvent.VK_UP ? -1 : 0;
                if (step != 0 && !model.isEmpty()) {
                    int next = Math.floorMod(list.getSelectedIndex() + step, model.size());
                    list.setSelectedIndex(next);
                    list.ensureIndexIsVisible(next);
                }
            }
        });
        Widgets.onChange(search, this::filter);
        panel.add(Widgets.label("Who is buying?", Theme.strong(20), Theme.INK), "gapbottom 14");
        panel.add(search, "h 44!, gapbottom 8");
        panel.add(new JScrollPane(list), "h 300!");
        form.setOpaque(false);
        form.add(name);
        form.add(mobile);
        form.setVisible(false);
        panel.add(form);
        JPanel buttons = new JPanel(new MigLayout("insets 0, gap 10", "[grow, fill, sg][grow, fill, sg]"));
        buttons.setOpaque(false);
        buttons.add(add, "h 44!");
        buttons.add(use, "h 44!");
        panel.add(buttons, "gaptop 14");
        add.addActionListener(e -> showForm(!form.isVisible()));
        use.addActionListener(e -> {
            if (form.isVisible()) {
                saveNew();
            } else {
                choose(list.getSelectedValue());
            }
        });
        dialog.getRootPane().setDefaultButton(use);
    }

    void open() {
        Async.run(where, CustomerDao::all, customers -> {
            all = customers;
            filter();
        });
        Widgets.open(dialog);
    }

    private void showForm(boolean on) {
        form.setVisible(on);
        panel.getComponent(1).setVisible(!on);
        panel.getComponent(2).setVisible(!on);
        add.setText(on ? "Back to the list" : "New customer");
        use.setText(on ? "Save and use" : "Use this customer");
        if (on) {
            name.set(search.getText().matches(".*\\d.*") ? "" : search.getText().trim());
            mobile.set(search.getText().matches("[0-9 +]+") ? search.getText().trim() : "");
        }
        use.setEnabled(on || !model.isEmpty());
        dialog.pack();
        dialog.setLocationRelativeTo(dialog.getOwner());
        (on ? name.input : search).requestFocusInWindow();
    }

    private void filter() {
        String text = search.getText().trim().toLowerCase(Locale.ROOT);
        model.clear();
        all.stream().filter(c -> c.name().toLowerCase(Locale.ROOT).contains(text) || c.mobile().contains(text))
                .forEach(model::addElement);
        list.setSelectedIndex(0);
        use.setEnabled(!model.isEmpty());
    }

    private void saveNew() {
        if (!(name.required("Enter a name.") & mobile.phone())) {
            return;
        }
        String wantedName = name.get();
        String wantedMobile = mobile.get();
        Async.run(dialog, () -> new Customer(CustomerDao.add(wantedName, wantedMobile, ""), wantedName, wantedMobile,
                "", 0, 0), this::choose);
    }

    private void choose(Customer c) {
        if (c != null) {
            dialog.dispose();
            chosen.accept(c);
        }
    }
}
