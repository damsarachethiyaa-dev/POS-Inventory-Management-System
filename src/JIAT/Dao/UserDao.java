package JIAT.Dao;

import JIAT.Common.PasswordUtil;
import JIAT.Common.UserMessage;
import JIAT.Model.User;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class UserDao {

    private record Login(User user, String password) {
    }

    private UserDao() {
    }

    /** Returns the person signing in, or explains why they can't. */
    public static User signIn(String email, String password) throws UserMessage {
        return Sql.with(con -> {
            List<Login> found = Sql.list(con, "SELECT * FROM user WHERE Email = ?",
                    rs -> new Login(read(rs), rs.getString("Password")), email);
            if (found.isEmpty() || !PasswordUtil.verify(password, found.get(0).password())) {
                throw new UserMessage("That email and password don't match.");
            }
            Login login = found.get(0);
            if (!login.user().isActive()) {
                throw new UserMessage("This account is switched off. Ask an admin to switch it on.");
            }
            if (PasswordUtil.isPlainText(login.password())) {
                Sql.update(con, "UPDATE user SET Password = ? WHERE UserID = ?",
                        PasswordUtil.hash(password), login.user().id());
            }
            return login.user();
        });
    }

    public static boolean hasAdmin() throws UserMessage {
        return Sql.with(con -> activeAdmins(con, 0) > 0);
    }

    public static List<User> all() throws UserMessage {
        return Sql.list("SELECT * FROM user ORDER BY UserID", UserDao::read);
    }

    public static void add(String role, String name, String mobile, String email, String address, String status,
            String password) throws UserMessage {
        Sql.transaction(con -> {
            checkEmail(con, email, 0);
            return Sql.update(con, "INSERT INTO user (UserRole, UserName, MobileNumber, Email, Address, Status, Password)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?)", role, name, mobile, email, address, status, PasswordUtil.hash(password));
        });
    }

    /** A blank password keeps the current one. */
    public static void update(int id, String role, String name, String mobile, String email, String address,
            String status, String password) throws UserMessage {
        Sql.transaction(con -> {
            checkEmail(con, email, id);
            boolean staysAdmin = User.ADMIN.equals(role) && User.ACTIVE.equals(status);
            if (!staysAdmin && activeAdmins(con, id) == 0) {
                throw new UserMessage("This is the only active admin. Make someone else an admin first.");
            }
            if (!password.isEmpty()) {
                Sql.update(con, "UPDATE user SET Password = ? WHERE UserID = ?", PasswordUtil.hash(password), id);
            }
            return Sql.update(con, "UPDATE user SET UserRole = ?, UserName = ?, MobileNumber = ?, Email = ?,"
                    + " Address = ?, Status = ? WHERE UserID = ?", role, name, mobile, email, address, status, id);
        });
    }

    public static void delete(int id) throws UserMessage {
        Sql.transaction(con -> {
            if (activeAdmins(con, id) == 0) {
                throw new UserMessage("This is the only active admin. Make someone else an admin first.");
            }
            return Sql.update(con, "DELETE FROM user WHERE UserID = ?", id);
        });
    }

    private static int activeAdmins(Connection con, int exceptId) throws SQLException {
        return Sql.list(con, "SELECT COUNT(*) FROM user WHERE UserRole = 'Admin' AND Status = 'Active' AND UserID <> ?",
                rs -> rs.getInt(1), exceptId).get(0);
    }

    private static void checkEmail(Connection con, String email, int exceptId) throws SQLException, UserMessage {
        if (!Sql.list(con, "SELECT 1 FROM user WHERE Email = ? AND UserID <> ?", rs -> 1, email, exceptId).isEmpty()) {
            throw new UserMessage("Another account already uses " + email + ".");
        }
    }

    private static User read(ResultSet rs) throws SQLException {
        return new User(rs.getInt("UserID"), rs.getString("UserRole"), rs.getString("UserName"),
                Sql.text(rs, "MobileNumber"), rs.getString("Email"), Sql.text(rs, "Address"), rs.getString("Status"));
    }
}
