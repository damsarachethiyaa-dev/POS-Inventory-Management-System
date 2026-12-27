package JIAT.Database;

import JIAT.Model.Customer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Creates the tables, and adds what version 2 needs to a version 1 database. Nothing is ever removed. */
final class Schema {

    private Schema() {
    }

    static void createDatabase(Connection server, String name) throws SQLException {
        try (Statement st = server.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + name + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
    }

    static void upgrade(Connection con) throws SQLException {
        runScript(con, "schema.sql");
        addColumn(con, "product", "LowStockAt", "INT NOT NULL DEFAULT 50");
        addColumn(con, "orderdetails", "CreatedAt", "DATETIME NULL");
        addColumn(con, "orderdetails", "PaymentMethod", "VARCHAR(10) NULL");
        addColumn(con, "orderdetails", "CashReceived", "INT NULL");
        addColumn(con, "orderdetails", "CashierName", "VARCHAR(255) NULL");
        addColumn(con, "orderdetails", "Status", "VARCHAR(20) NOT NULL DEFAULT 'Completed'");
        fillOrderTimes(con);
        addWalkInCustomer(con);
    }

    static void addSamples(Connection con) throws SQLException {
        runScript(con, "sample-data.sql");
        fillOrderTimes(con);
    }

    private static void addColumn(Connection con, String table, String column, String type) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM information_schema.COLUMNS"
                + " WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?")) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        try (Statement st = con.createStatement()) {
            st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    /** Version 1 stored the date as text (dd-MM-yyyy). Copy it into the real date column. */
    private static void fillOrderTimes(Connection con) throws SQLException {
        Map<Integer, LocalDate> dates = new LinkedHashMap<>();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT Order_Pk, OrderDate FROM orderdetails WHERE CreatedAt IS NULL")) {
            while (rs.next()) {
                try {
                    dates.put(rs.getInt(1), LocalDate.parse(rs.getString(2).trim(), format));
                } catch (DateTimeParseException e) {
                    // An unreadable date stays empty; the bill is still listed.
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE orderdetails SET CreatedAt = ? WHERE Order_Pk = ?")) {
            for (Map.Entry<Integer, LocalDate> entry : dates.entrySet()) {
                ps.setString(1, entry.getValue() + " 00:00:00");
                ps.setInt(2, entry.getKey());
                ps.executeUpdate();
            }
        }
    }

    private static void addWalkInCustomer(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO customer (CustomerName)"
                + " SELECT ? FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM customer)")) {
            ps.setString(1, Customer.WALK_IN);
            ps.executeUpdate();
        }
    }

    private static void runScript(Connection con, String name) throws SQLException {
        String text;
        try (InputStream in = Schema.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new SQLException("The file " + name + " is missing from the program.");
            }
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("The file " + name + " could not be read.", e);
        }
        String noComments = text.replaceAll("(?m)^\\s*--.*$", "");
        try (Statement st = con.createStatement()) {
            for (String sql : noComments.split(";\\s*(\\r?\\n|$)")) {
                if (!sql.isBlank()) {
                    st.executeUpdate(sql);
                }
            }
        }
    }
}
