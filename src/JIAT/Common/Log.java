package JIAT.Common;

import JIAT.Database.Settings;
import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Writes problems to pos.log in the settings folder, keeping at most two files of 1 MB. */
public final class Log {

    private static final Logger LOGGER = Logger.getLogger("pos");

    static {
        try {
            FileHandler handler = new FileHandler(file().getPath().replace("%", "%%"), 1_000_000, 2, true);
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "The log file can't be written", e);
        }
    }

    private Log() {
    }

    public static File file() {
        return new File(Settings.homeFolder(), "pos.log");
    }

    public static void problem(String what, Throwable e) {
        LOGGER.log(Level.WARNING, what, e);
    }
}
