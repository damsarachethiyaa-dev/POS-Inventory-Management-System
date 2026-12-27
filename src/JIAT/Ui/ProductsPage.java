package JIAT.Ui;

import JIAT.Dao.CategoryDao;
import JIAT.Dao.ProductDao;
import JIAT.Model.Category;
import JIAT.Model.Product;
import java.awt.Component;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;

final class ProductsPage extends ListPage<Product> {

    private static final Category EVERY = new Category(0, "All categories", 0);

    private final Field name = Field.text("Name", 50);
    private final Field price = Field.number("Price (Rs)", false);
    private final JLabel inStock = Widgets.label("", Theme.strong(15), Theme.INK);
    private final Field stock = Field.number("Stock", true);
    private final Field low = Field.number("Warn me when stock is below", false);
    private final JComboBox<Category> category = new JComboBox<>();
    private final Field categoryField = Field.choice("Category", category);
    private final Field description = Field.text("Description (optional)", 50);
    private final JComboBox<Category> show = new JComboBox<>();
    private final JCheckBox lowOnly = new JCheckBox("Low stock only");
    private List<Category> categories = List.of();
    private boolean changing;

    ProductsPage() {
        super("product", "products");
        lowOnly.setOpaque(false);
        category.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value == null ? "Choose a category" : value, index, selected, focus);
                if (value == null) {
                    setForeground(Theme.MUTED);
                }
                return this;
            }
        });
        category.addActionListener(e -> {
            if (!changing) {
                categoryField.problem(null);
            }
        });
        lowOnly.addActionListener(e -> filter());
        show.addItem(EVERY);
        show.setMaximumRowCount(14);
        show.addActionListener(e -> {
            if (!changing) {
                filter();
            }
        });
        tools.add(lowOnly);
        tools.add(show, "w 190!");
        form.add(name);
        form.add(categoryField);
        form.add(price);
        form.add(inStock, "gapbottom 8");
        form.add(stock);
        form.add(low);
        form.add(description);
        DataTable<Product> table = new DataTable<>(Product::id, this::selected, List.of(
                new DataTable.Column<>("No.", 60, Product::id),
                new DataTable.Column<>("Name", 260, Product::name),
                new DataTable.Column<>("Category", 170, Product::categoryName),
                new DataTable.Column<>("Price", 90, Product::price),
                new DataTable.Column<>("Stock", 80, Product::quantity),
                new DataTable.Column<>("State", 130, p -> p.quantity() == 0 ? new DataTable.Mark("Out of stock", Theme.BAD)
                        : p.isLow() ? new DataTable.Mark("Low", new java.awt.Color(0xE08A00))
                        : new DataTable.Mark("In stock", Theme.GOOD))));
        table.alignHeadings(0, 3, 4);
        build(table);
    }

    /** Used by the dashboard to show what needs ordering. */
    void showLowStock() {
        lowOnly.setSelected(true);
        filter();
    }

    @Override
    List<Product> load() throws Exception {
        categories = CategoryDao.all();
        return ProductDao.all();
    }

    @Override
    void loaded(List<Product> rows) {
        changing = true;
        fillCombo(show, true);
        fillCombo(category, false);
        changing = false;
    }

    private void fillCombo(JComboBox<Category> box, boolean withEvery) {
        Category before = (Category) box.getSelectedItem();
        box.removeAllItems();
        if (withEvery) {
            box.addItem(EVERY);
        }
        categories.forEach(box::addItem);
        if (before != null) {
            choose(box, before.id());
        } else if (!withEvery) {
            box.setSelectedIndex(-1);
        }
    }

    private static void choose(JComboBox<Category> box, int id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).id() == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    @Override
    boolean matches(Product p) {
        Category wanted = (Category) show.getSelectedItem();
        return (wanted == null || wanted.id() == 0 || wanted.id() == p.categoryId()) && (!lowOnly.isSelected() || p.isLow());
    }

    @Override
    String words(Product p) {
        return p.id() + " " + p.name() + " " + p.categoryName() + " " + p.description();
    }

    @Override
    String name(Product p) {
        return p.name();
    }

    @Override
    String deleteDetail(Product p) {
        return "It leaves the product list for good. Old bills that include it stay as they are.";
    }

    @Override
    void fill(Product p) {
        name.set(p == null ? "" : p.name());
        price.set(p == null ? "" : String.valueOf(p.price()));
        stock.set("");
        inStock.setVisible(p != null);
        if (p == null) {
            stock.name("Stock").hint("");
            low.set("10");
            category.setSelectedIndex(-1);
        } else {
            inStock.setText(p.quantity() + " in stock now");
            stock.name("Add stock").hint("For example 24, or -2 for damaged items");
            low.set(String.valueOf(p.lowStockAt()));
            choose(category, p.categoryId());
        }
        description.set(p == null ? "" : p.description());
        categoryField.problem(null);
    }

    @Override
    boolean valid(Product p) {
        boolean ok = name.required("Enter a name.") & price.required("Enter a price in whole rupees.");
        ok &= categoryField.problem(category.getSelectedItem() != null ? null
                : categories.isEmpty() ? "Add a category first, on the Categories page." : "Choose a category.");
        return ok & stock.problem(p == null && stock.getNumber() < 0 ? "Stock can't be below zero." : null);
    }

    @Override
    Task saving(Product p) {
        String newName = name.get();
        int newPrice = price.getNumber();
        int amount = stock.getNumber();
        int warnAt = low.getNumber();
        int inCategory = ((Category) category.getSelectedItem()).id();
        String text = description.get();
        return p == null ? () -> ProductDao.add(newName, amount, newPrice, text, inCategory, warnAt)
                : () -> ProductDao.update(p.id(), newName, amount, newPrice, text, inCategory, warnAt);
    }

    @Override
    void remove(Product p) throws Exception {
        ProductDao.delete(p.id());
    }
}
