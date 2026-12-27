package JIAT.Model;

public record Customer(int id, String name, String mobile, String email, int bills, long spent) {

    /** The customer used when nobody gives a name. */
    public static final String WALK_IN = "Walk-in Customer";
}
