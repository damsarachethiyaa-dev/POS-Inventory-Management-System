package JIAT.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;

/**
 * A searchable table with a form beside it. Nothing selected means the form
 * adds a new record; selecting a row means it edits that one.
 */
abstract class ListPage<T> extends Page {

    interface Task {
        void run() throws Exception;
    }

    private final String one;
    private final String many;
    private final JLabel title;
    private final JTextField search;
    final JPanel tools = new JPanel(new MigLayout("insets 0, gap 10", "", "[40!, fill]"));
    final JPanel form = new JPanel(new MigLayout("insets 0, wrap 1, gap 0, hidemode 3", "[grow, fill]"));
    private final JLabel formTitle = Widgets.label("", Theme.strong(20), Theme.INK);
    private final JButton save = Widgets.primary("Save");
    private final JButton delete = Widgets.danger("Delete");
    private final JButton close = Widgets.quiet("", Icons.CLOSE.at(18), "Stop editing");
    private DataTable<T> table;
    private List<T> all = new ArrayList<>();
    private T editing;
    private boolean loaded;

    ListPage(String one, String many) {
        super(new MigLayout("insets 24 28 0 28, gap 0, wrap 1", "[grow, fill]", "[][][grow, fill]"),
                new MigLayout("insets 24 26 24 26, gap 0, wrap 1", "[grow, fill]", "[40!][grow, fill][]"));
        this.one = one;
        this.many = many;
        title = Widgets.label(capital(many), Theme.strong(26), Theme.INK);
        search = Widgets.search("Search " + many);
    }

    /** Called once by each page after its own fields exist. */
    final void build(DataTable<T> theTable) {
        table = theTable;
        JPanel header = new JPanel(new MigLayout("insets 0, gap 0", "[grow][]", "[40!, center]"));
        header.setOpaque(false);
        header.add(title);
        tools.setOpaque(false);
        header.add(tools, "h 40!");
        work.add(header, "gapbottom 16");
        search.setFont(Theme.text(15));
        work.add(search, "h 44!, gapbottom 8");
        work.add(new JScrollPane(table));
        Widgets.onChange(search, this::filter);

        JPanel head = new JPanel(new MigLayout("insets 0", "[grow][]"));
        head.setOpaque(false);
        head.add(formTitle);
        head.add(close, "w 34!, h 34!");
        side.add(head);
        form.setOpaque(false);
        JScrollPane scroll = new JScrollPane(form);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        side.add(scroll, "gaptop 16");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gap 0, hidemode 3", "[][grow, fill]", "[48!, fill]"));
        buttons.setOpaque(false);
        buttons.add(delete, "cell 0 0, gapright 10");
        buttons.add(save, "cell 1 0");
        side.add(buttons, "gaptop 14");
        save.addActionListener(e -> save());
        delete.addActionListener(e -> delete());
        close.addActionListener(e -> table.clearSelection());
        Widgets.onKey(this, WHEN_IN_FOCUSED_WINDOW, "F2", search::requestFocusInWindow);
        Widgets.onKey(form, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "ENTER", save::doClick);
        Widgets.onKey(this, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "ESCAPE", table::clearSelection);
        edit(null);
    }

    abstract List<T> load() throws Exception;

    /** Text the search looks through. */
    abstract String words(T row);

    abstract String name(T row);

    /** Puts a record into the form; null means empty fields for a new one. */
    abstract void fill(T row);

    /** Marks fields that need fixing. */
    abstract boolean valid(T row);

    /** Reads the form now, and returns the work that saves it. */
    abstract Task saving(T row);

    abstract void remove(T row) throws Exception;

    boolean mayDelete(T row) {
        return true;
    }

    boolean matches(T row) {
        return true;
    }

    String deleteDetail(T row) {
        return "This can't be undone.";
    }

    /** Runs after the rows are loaded, for lists that depend on them. */
    void loaded(List<T> rows) {
    }

    @Override
    void refresh() {
        Async.run(this, (Callable<List<T>>) this::load, rows -> {
            all = rows;
            loaded = true;
            loaded(rows);
            filter();
            T now = table.selectedRow();
            if (editing != null && now == null) {
                edit(null);
            } else if (now != null && !now.equals(editing)) {
                edit(now);
            }
        });
    }

    List<T> rows() {
        return all;
    }

    final void filter() {
        String[] wanted = search.getText().trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<T> shown = all.stream().filter(this::matches).filter(row -> {
            String text = words(row).toLowerCase(Locale.ROOT);
            for (String word : wanted) {
                if (!text.contains(word)) {
                    return false;
                }
            }
            return true;
        }).toList();
        table.setRows(shown, !loaded ? "" : all.isEmpty() ? "No " + many + " yet. Add the first one on the right."
                : "No " + many + " match your search.");
        if (table.selectedRow() == null && editing != null) {
            edit(null);
        }
    }

    final void selected(T row) {
        edit(row);
    }

    private void edit(T row) {
        editing = row;
        formTitle.setText(row == null ? "New " + one : "Edit " + one);
        save.setText(row == null ? "Add " + one : "Save changes");
        delete.setVisible(row != null && mayDelete(row));
        close.setVisible(row != null);
        fill(row);
    }

    private void save() {
        T row = editing;
        if (!save.isEnabled() || !valid(row)) {
            return;
        }
        Task task = saving(row);
        String what = row == null ? capital(one) + " added." : "Changes saved.";
        busy(task, () -> {
            Toast.show(this, what);
            if (row == null) {
                edit(null);
                focusFirst();
            }
        });
    }

    private void delete() {
        T row = editing;
        if (row != null && Widgets.confirm(this, "Delete " + name(row) + "?", deleteDetail(row), "Delete")) {
            busy(() -> remove(row), () -> {
                Toast.show(this, name(row) + " was deleted.");
                table.clearSelection();
            });
        }
    }

    private void busy(Task task, Runnable after) {
        save.setEnabled(false);
        delete.setEnabled(false);
        Async.run(this, () -> {
            task.run();
            return true;
        }, ok -> {
            ready();
            after.run();
            refresh();
        }, problem -> {
            ready();
            Toast.show(this, problem);
        });
    }

    private void ready() {
        save.setEnabled(true);
        delete.setEnabled(true);
    }

    private void focusFirst() {
        for (java.awt.Component c : form.getComponents()) {
            if (c instanceof Field f) {
                f.input.requestFocusInWindow();
                return;
            }
        }
    }

    static String capital(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
