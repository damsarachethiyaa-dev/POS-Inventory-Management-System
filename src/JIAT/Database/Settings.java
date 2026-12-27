package JIAT.Database;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.FileInputStream;
import java.io.OutputStreamWriter;
import java.io.FileOutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Connection details and shop name, kept in db.properties and never in the code. */
public record Settings(String server, String port, String database, String user, String password, String shopName) {

    private static final String FILE = "db.properties";
    public static final String DEFAULT_SHOP = "POS & Inventory";

    public static Settings defaults() {
        return new Settings("localhost", "3306", "pos_system", "root", "", DEFAULT_SHOP);
    }

    /** Folder for this person's own settings and log file. */
    public static File homeFolder() {
        File folder = new File(System.getProperty("user.home"), ".pos-inventory");
        folder.mkdirs();
        return folder;
    }

    /** Returns null when no settings file exists yet. */
    public static Settings load() {
        File file = find();
        if (file == null) {
            return null;
        }
        Properties p = new Properties();
        try (Reader in = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (IOException e) {
            return null;
        }
        Settings d = defaults();
        return new Settings(
                p.getProperty("db.server", d.server).trim(),
                p.getProperty("db.port", d.port).trim(),
                p.getProperty("db.name", d.database).trim(),
                p.getProperty("db.user", d.user).trim(),
                p.getProperty("db.password", ""),
                p.getProperty("shop.name", d.shopName).trim());
    }

    /** Saves over the file in use, or into the home folder when there is none or it is read-only. */
    public void save() throws IOException {
        Properties p = new Properties();
        p.setProperty("db.server", server);
        p.setProperty("db.port", port);
        p.setProperty("db.name", database);
        p.setProperty("db.user", user);
        p.setProperty("db.password", password);
        p.setProperty("shop.name", shopName);
        String chosen = System.getProperty("pos.settings");
        File current = chosen != null ? new File(chosen) : find();
        File home = new File(homeFolder(), FILE);
        boolean usable = current != null && (chosen != null || current.canWrite());
        File target = usable ? current : home;
        try (Writer out = new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8)) {
            p.store(out, "Settings for POS & Inventory. This file holds a password, so keep it private.");
        }
    }

    private static File find() {
        String chosen = System.getProperty("pos.settings");
        if (chosen != null) {
            File file = new File(chosen);
            return file.isFile() ? file : null;
        }
        List<File> folders = new ArrayList<>();
        folders.add(new File("").getAbsoluteFile());
        try {
            File beside = new File(Settings.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParentFile();
            if (beside != null) {
                folders.add(beside);
                folders.add(beside.getParentFile());
            }
        } catch (Exception e) {
            // Running from an unusual place: the other folders are still checked.
        }
        folders.add(homeFolder());
        for (File folder : folders) {
            if (folder != null && new File(folder, FILE).isFile()) {
                return new File(folder, FILE);
            }
        }
        return null;
    }
}
