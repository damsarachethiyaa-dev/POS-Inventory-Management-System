package JIAT.Ui;

import JIAT.Dao.CustomerDao;
import JIAT.Model.Customer;
import JIAT.Model.User;
import JIAT.Report.Reports;
import java.util.List;
import javax.swing.JButton;

final class CustomersPage extends ListPage<Customer> {

    private final User user;
    private final Field name = Field.text("Name", 50);
    private final Field mobile = Field.text("Phone (optional)", 20);
    private final Field email = Field.text("Email (optional)", 50);

    CustomersPage(User user) {
        super("customer", "customers");
        this.user = user;
        JButton pdf = Widgets.secondary("Save as PDF");
        pdf.addActionListener(e -> Async.run(this, () -> {
            Reports.open(Reports.customers(CustomerDao.all()));
            return true;
        }, ok -> Toast.show(this, "Saved in " + Reports.folder() + ".")));
        tools.add(pdf, "h 40!");
        form.add(name);
        form.add(mobile);
        form.add(email);
        DataTable<Customer> table = new DataTable<>(Customer::id, this::selected, List.of(
                new DataTable.Column<>("Name", 230, Customer::name),
                new DataTable.Column<>("Phone", 140, Customer::mobile),
                new DataTable.Column<>("Email", 250, Customer::email),
                new DataTable.Column<>("Bills", 80, Customer::bills),
                new DataTable.Column<>("Spent", 110, Customer::spent)));
        table.alignHeadings(3, 4);
        build(table);
    }

    @Override
    List<Customer> load() throws Exception {
        return CustomerDao.all();
    }

    @Override
    String words(Customer c) {
        return c.name() + " " + c.mobile() + " " + c.email();
    }

    @Override
    String name(Customer c) {
        return c.name();
    }

    @Override
    boolean mayDelete(Customer c) {
        return user.isAdmin();
    }

    @Override
    void fill(Customer c) {
        name.set(c == null ? "" : c.name());
        mobile.set(c == null ? "" : c.mobile());
        email.set(c == null ? "" : c.email());
    }

    @Override
    boolean valid(Customer c) {
        return name.required("Enter a name.") & mobile.phone() & email.email(true);
    }

    @Override
    Task saving(Customer c) {
        String newName = name.get();
        String newMobile = mobile.get();
        String newEmail = email.get();
        return c == null ? () -> CustomerDao.add(newName, newMobile, newEmail)
                : () -> CustomerDao.update(c.id(), newName, newMobile, newEmail);
    }

    @Override
    void remove(Customer c) throws Exception {
        CustomerDao.delete(c.id());
    }
}
