package JIAT.Ui;

import JIAT.Dao.CategoryDao;
import JIAT.Model.Category;
import java.util.List;

final class CategoriesPage extends ListPage<Category> {

    private final Field name = Field.text("Name", 50);

    CategoriesPage() {
        super("category", "categories");
        form.add(name);
        DataTable<Category> table = new DataTable<>(Category::id, this::selected, List.of(
                new DataTable.Column<>("Name", 420, Category::name),
                new DataTable.Column<>("Products", 120, Category::products)));
        table.alignHeadings(1);
        build(table);
    }

    @Override
    List<Category> load() throws Exception {
        return CategoryDao.all();
    }

    @Override
    String words(Category c) {
        return c.name();
    }

    @Override
    String name(Category c) {
        return c.name();
    }

    @Override
    void fill(Category c) {
        name.set(c == null ? "" : c.name());
    }

    @Override
    boolean valid(Category c) {
        return name.required("Enter a name.");
    }

    @Override
    Task saving(Category c) {
        String text = name.get();
        return c == null ? () -> CategoryDao.add(text) : () -> CategoryDao.rename(c.id(), text);
    }

    @Override
    void remove(Category c) throws Exception {
        CategoryDao.delete(c.id());
    }
}
