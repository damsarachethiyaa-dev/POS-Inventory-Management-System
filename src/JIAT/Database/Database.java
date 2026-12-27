package JIAT.Database;

import JIAT.Common.UserMessage;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.regex.Pattern;

/** Opens connections to MySQL. Whoever asks for a connection closes it. */
public final class Database {

    private static final int UNKNOWN_DATABASE = 1049;
    private static final int WRONG_LOGIN = 1045;
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_]{1,60}");

    private static volatile Settings settings;

    private Database() {
    }

    public static void use(Settings newSettings) {
        settings = newSettings;
    }

    public static Settings settings() {
        return settings == null ? Settings.defaults() : settings;
    }

    public static Connection connect() throws SQLException {
        return open(settings(), settings().database());
    }

    /**
     * Checks the settings, creates the database when it is missing, and brings
     * the tables up to date. Returns true when a new database was created.
     */
    public static boolean prepare(Settings wanted, boolean withSamples) throws UserMessage {
        if (!SAFE_NAME.matcher(wanted.database()).matches()) {
            throw new UserMessage("The database name can only use letters, numbers and _.");
        }
        try {
            boolean created = false;
            try (Connection con = open(wanted, wanted.database())) {
                Schema.upgrade(con);
            } catch (SQLException e) {
                if (e.getErrorCode() != UNKNOWN_DATABASE) {
                    throw e;
                }
                try (Connection server = open(wanted, "")) {
                    Schema.createDatabase(server, wanted.database());
                }
                try (Connection con = open(wanted, wanted.database())) {
                    Schema.upgrade(con);
                    if (withSamples) {
                        Schema.addSamples(con);
                    }
                }
                created = true;
            }
            use(wanted);
            return created;
        } catch (SQLException e) {
            throw new UserMessage(explain(e, wanted), e);
        }
    }

    private static Connection open(Settings s, String database) throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://" + s.server() + ":" + s.port() + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&characterEncoding=UTF-8&connectTimeout=5000", s.user(), s.password());
    }

    /** Turns a database error into something a shop owner can act on. */
    public static String explain(SQLException e, Settings s) {
        if (e.getErrorCode() == WRONG_LOGIN) {
            return "MySQL did not accept that user name and password.";
        }
        if (e.getErrorCode() == UNKNOWN_DATABASE) {
            return "The database \"" + s.database() + "\" was not found.";
        }
        String state = e.getSQLState();
        if (state != null && state.startsWith("08")) {
            return "MySQL is not answering at " + s.server() + ":" + s.port() + ". Check that it is running.";
        }
        return "The database reported a problem: " + e.getMessage();
    }
}
