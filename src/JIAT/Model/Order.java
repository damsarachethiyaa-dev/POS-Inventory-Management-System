package JIAT.Model;

import java.time.LocalDateTime;

/** One saved bill. Payment and cashier are null on bills made before version 2. */
public record Order(int pk, String number, int customerId, String customerName, LocalDateTime when,
        int total, String payment, Integer cash, String cashier, String status) {

    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";
    public static final String CASH = "Cash";
    public static final String CARD = "Card";

    public boolean isCancelled() {
        return CANCELLED.equalsIgnoreCase(status);
    }

    public int change() {
        return cash == null ? 0 : cash - total;
    }
}
