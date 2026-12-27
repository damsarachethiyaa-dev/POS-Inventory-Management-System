package JIAT.Connetion;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ConnetionProvider {

    private static final String CONFIG_FILE = "db.properties";

    private static ConnetionProvider instance;

    private final String server;
    private final String port;
    private final String database;
    private final String userName;
    private final String password;
    private final boolean configFound;

    /** Settings come from db.properties, so no password is stored in the code. */
    private ConnetionProvider() {
        Properties settings = new Properties();
        File file = findConfig();
        boolean loaded = false;
        if (file != null) {
            try (Reader in = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                settings.load(in);
                loaded = true;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        configFound = loaded;
        server = settings.getProperty("db.server", "localhost").trim();
        port = settings.getProperty("db.port", "3306").trim();
        database = settings.getProperty("db.name", "pos_system").trim();
        userName = settings.getProperty("db.user", "root").trim();
        password = settings.getProperty("db.password", "");
    }

    /** Looks in the working folder, then beside the jar, then one folder above it. */
    private static File findConfig() {
        List<File> folders = new ArrayList<>();
        folders.add(new File("").getAbsoluteFile());
        try {
            File code = new File(ConnetionProvider.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File folder = code.getParentFile();
            if (folder != null) {
                folders.add(folder);
                folders.add(folder.getParentFile());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        for (File folder : folders) {
            if (folder != null && new File(folder, CONFIG_FILE).isFile()) {
                return new File(folder, CONFIG_FILE);
            }
        }
        return null;
    }

    public static ConnetionProvider getInstance() {
        if (instance == null) {
            instance = new ConnetionProvider();
        }
        return instance;
    }

    /**
     * Opens a new connection. The caller owns it and must close it.
     */
    public Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(
                "jdbc:mysql://" + server + ":" + port + "/" + database + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                userName,
                password
            );
        } catch (SQLException e) {
            throw new SQLException("Cannot connect to the database \"" + database + "\". "
                    + (configFound
                            ? "Please check that MySQL is running and that the settings in " + CONFIG_FILE + " are correct."
                            : "The settings file " + CONFIG_FILE + " was not found next to the program."), e.getSQLState(), e.getErrorCode(), e);
        }
    }
}
