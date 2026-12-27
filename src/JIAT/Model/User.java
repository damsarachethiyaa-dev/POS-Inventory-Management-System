package JIAT.Model;

public record User(int id, String role, String name, String mobile, String email, String address, String status) {

    public static final String ADMIN = "Admin";
    public static final String CASHIER = "Cashier";
    public static final String ACTIVE = "Active";
    public static final String INACTIVE = "Inactive";

    public boolean isAdmin() {
        return ADMIN.equalsIgnoreCase(role);
    }

    public boolean isActive() {
        return ACTIVE.equalsIgnoreCase(status);
    }
}
