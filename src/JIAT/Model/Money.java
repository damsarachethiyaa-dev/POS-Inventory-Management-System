package JIAT.Model;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Prices are whole rupees. */
public final class Money {

    private Money() {
    }

    /** 3860 becomes "3,860". */
    public static String number(long amount) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(amount);
    }

    /** 3860 becomes "Rs 3,860". */
    public static String rupees(long amount) {
        return "Rs " + number(amount);
    }
}
