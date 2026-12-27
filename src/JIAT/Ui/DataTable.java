package JIAT.Ui;

import JIAT.Model.Money;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/** A read-only table of records. Click a heading to sort. */
final class DataTable<T> extends JTable {

    /** Values can be text, numbers, dates or a Mark. */
    record Column<T>(String title, int width, Function<T, Object> value) {
    }

    /** Text with a coloured dot, for states. The word always says what the colour means. */
    record Mark(String text, Color color) implements Comparable<Mark> {

        @Override
        public int compareTo(Mark other) {
            return text.compareTo(other.text);
        }
    }

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");

    private final List<Column<T>> columns;
    private final ToIntFunction<T> id;
    private List<T> rows = new ArrayList<>();
    private String emptyText = "";
    private int hover = -1;
    private boolean changing;

    DataTable(ToIntFunction<T> id, Consumer<T> selected, List<Column<T>> columns) {
        this.columns = columns;
        this.id = id;
        Model model = new Model();
        setModel(model);
        TableRowSorter<Model> sorter = new TableRowSorter<>(model);
        for (int i = 0; i < columns.size(); i++) {
            sorter.setComparator(i, DataTable::compare);
            getColumnModel().getColumn(i).setPreferredWidth(columns.get(i).width());
        }
        setRowSorter(sorter);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setFont(Theme.text(14.5f));
        setDefaultRenderer(Object.class, new Cell());
        JTableHeader header = getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(Theme.text(13));
        getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !changing) {
                selected.accept(selectedRow());
            }
        });
        MouseAdapter hoverer = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoverRow(rowAtPoint(e.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow(-1);
            }
        };
        addMouseListener(hoverer);
        addMouseMotionListener(hoverer);
        // Enter and Tab keep their normal meaning instead of moving between cells.
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "none");
        setFocusTraversalKeys(java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
    }

    /** Replaces the rows, keeping the sorting and the selected record. */
    void setRows(List<T> newRows, String textWhenEmpty) {
        T before = selectedRow();
        List<? extends RowSorter.SortKey> keys = getRowSorter().getSortKeys();
        changing = true;
        rows = new ArrayList<>(newRows);
        emptyText = textWhenEmpty;
        hover = -1;
        ((AbstractTableModel) getModel()).fireTableDataChanged();
        getRowSorter().setSortKeys(keys);
        if (before != null) {
            select(id.applyAsInt(before));
        }
        changing = false;
        repaint();
    }

    T selectedRow() {
        int row = getSelectedRow();
        return row < 0 || row >= getRowCount() ? null : rows.get(convertRowIndexToModel(row));
    }

    void select(int wanted) {
        for (int i = 0; i < rows.size(); i++) {
            if (id.applyAsInt(rows.get(i)) == wanted) {
                int row = convertRowIndexToView(i);
                setRowSelectionInterval(row, row);
                scrollRectToVisible(getCellRect(row, 0, true));
                return;
            }
        }
    }

    private void hoverRow(int row) {
        if (row != hover) {
            int previous = hover;
            hover = row;
            for (int r : new int[]{previous, row}) {
                if (r >= 0 && r < getRowCount()) {
                    repaint(0, r * getRowHeight(), getWidth(), getRowHeight());
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getRowCount() == 0 && !emptyText.isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smoothText(g2);
            g2.setFont(Theme.text(15));
            g2.setColor(Theme.MUTED);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(emptyText, (getWidth() - fm.stringWidth(emptyText)) / 2, Math.max(60, getHeight() / 3));
            g2.dispose();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int compare(Object a, Object b) {
        if (a == null || b == null) {
            return a == b ? 0 : a == null ? -1 : 1;
        }
        if (a instanceof String s) {
            return s.compareToIgnoreCase((String) b);
        }
        return ((Comparable) a).compareTo(b);
    }

    private final class Model extends AbstractTableModel {

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.size();
        }

        @Override
        public String getColumnName(int column) {
            return columns.get(column).title();
        }

        @Override
        public Object getValueAt(int row, int column) {
            return columns.get(column).value().apply(rows.get(row));
        }
    }

    private final class Cell extends DefaultTableCellRenderer {

        private Color dot;
        private boolean bar;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
                int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            dot = null;
            bar = selected && column == 0;
            boolean number = value instanceof Number;
            setHorizontalAlignment(number ? SwingConstants.RIGHT : SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, value instanceof Mark ? 26 : 14, 0, 14));
            setBackground(selected ? Theme.SOFT : row == hover ? new Color(0xF8F9FA) : Theme.SURFACE);
            setForeground(Theme.INK);
            if (value == null) {
                setText("");
            } else if (number) {
                setText(Money.number(((Number) value).longValue()));
            } else if (value instanceof LocalDateTime time) {
                setText(time.toLocalTime().equals(LocalTime.MIDNIGHT) ? time.format(DATE) : time.format(DATE_TIME));
            } else if (value instanceof Mark mark) {
                setText(mark.text());
                dot = mark.color();
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (dot != null || bar) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (dot != null) {
                    g2.setColor(dot);
                    g2.fillOval(13, getHeight() / 2 - 3, 7, 7);
                }
                if (bar) {
                    g2.setColor(Theme.INK);
                    g2.fillRoundRect(0, getHeight() / 2 - 9, 3, 18, 3, 3);
                }
                g2.dispose();
            }
        }
    }

    /** Headings line up with their columns: numbers right, the rest left. */
    void alignHeadings(int... numberColumns) {
        for (int i = 0; i < columns.size(); i++) {
            boolean right = false;
            for (int n : numberColumns) {
                right |= n == i;
            }
            boolean toRight = right;
            var normal = getTableHeader().getDefaultRenderer();
            getColumnModel().getColumn(i).setHeaderRenderer((table, value, sel, focus, row, column) -> {
                Component c = normal.getTableCellRendererComponent(table, value, sel, focus, row, column);
                if (c instanceof javax.swing.JLabel l) {
                    l.setHorizontalAlignment(toRight ? SwingConstants.RIGHT : SwingConstants.LEFT);
                    l.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                }
                return c;
            });
        }
    }
}
