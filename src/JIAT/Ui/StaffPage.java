package JIAT.Ui;

import JIAT.Dao.UserDao;
import JIAT.Model.User;
import JIAT.Report.Reports;
import java.util.List;
import javax.swing.JButton;

final class StaffPage extends ListPage<User> {

    private final User me;
    private final Field name = Field.text("Name", 100);
    private final Field email = Field.text("Email (used to sign in)", 100);
    private final Field password = Field.password("Password");
    private final Segments role = new Segments(r -> { }, User.CASHIER, User.ADMIN);
    private final Segments status = new Segments(s -> { }, User.ACTIVE, User.INACTIVE);
    private final Field mobile = Field.text("Phone (optional)", 20);
    private final Field address = Field.text("Address (optional)", 50);

    StaffPage(User me) {
        super("staff member", "staff");
        this.me = me;
        JButton pdf = Widgets.secondary("Save as PDF");
        pdf.addActionListener(e -> Async.run(this, () -> {
            Reports.open(Reports.staff(UserDao.all()));
            return true;
        }, ok -> Toast.show(this, "Saved in " + Reports.folder() + ".")));
        tools.add(pdf, "h 40!");
        form.add(name);
        form.add(email);
        form.add(password);
        form.add(Widgets.label("Role", Theme.text(13.5f), Theme.MUTED), "gapbottom 4");
        form.add(role, "h 46!, gapbottom 14");
        form.add(Widgets.label("Account", Theme.text(13.5f), Theme.MUTED), "gapbottom 4");
        form.add(status, "h 46!, gapbottom 14");
        form.add(mobile);
        form.add(address);
        DataTable<User> table = new DataTable<>(User::id, this::selected, List.of(
                new DataTable.Column<>("Name", 210, User::name),
                new DataTable.Column<>("Email", 220, User::email),
                new DataTable.Column<>("Phone", 130, User::mobile),
                new DataTable.Column<>("Role", 100, User::role),
                new DataTable.Column<>("State", 120, u -> new DataTable.Mark(u.status(), u.isActive() ? Theme.GOOD : Theme.MUTED))));
        table.alignHeadings();
        build(table);
    }

    @Override
    List<User> load() throws Exception {
        return UserDao.all();
    }

    @Override
    String words(User u) {
        return u.name() + " " + u.email() + " " + u.mobile() + " " + u.role();
    }

    @Override
    String name(User u) {
        return u.name();
    }

    @Override
    String deleteDetail(User u) {
        return "They will no longer be able to sign in. Bills they made keep their name.";
    }

    /** Nobody can lock themselves out by accident. */
    @Override
    boolean mayDelete(User u) {
        return u.id() != me.id();
    }

    @Override
    void fill(User u) {
        name.set(u == null ? "" : u.name());
        email.set(u == null ? "" : u.email());
        password.set("");
        password.name(u == null ? "Password" : "New password (blank keeps the current one)");
        role.select(u != null && u.isAdmin() ? 1 : 0);
        status.select(u == null || u.isActive() ? 0 : 1);
        mobile.set(u == null ? "" : u.mobile());
        address.set(u == null ? "" : u.address());
    }

    @Override
    boolean valid(User u) {
        String typed = password.get();
        boolean ok = name.required("Enter a name.") & email.email(false) & mobile.phone();
        return ok & password.problem(u != null && typed.isEmpty() || typed.length() >= 6 ? null : "Use at least 6 characters.");
    }

    @Override
    Task saving(User u) {
        String newRole = role.selected() == 1 ? User.ADMIN : User.CASHIER;
        String newStatus = status.selected() == 0 ? User.ACTIVE : User.INACTIVE;
        String newName = name.get();
        String newEmail = email.get();
        String newMobile = mobile.get();
        String newAddress = address.get();
        String newPassword = password.get();
        return u == null ? () -> UserDao.add(newRole, newName, newMobile, newEmail, newAddress, newStatus, newPassword)
                : () -> UserDao.update(u.id(), newRole, newName, newMobile, newEmail, newAddress, newStatus, newPassword);
    }

    @Override
    void remove(User u) throws Exception {
        UserDao.delete(u.id());
    }
}
