package JIAT.Dao;

import JIAT.Common.UserMessage;
import JIAT.Database.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The few lines of JDBC that every query needs. */
final class Sql {

    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    interface Reader<T> {
        T read(ResultSet rs) throws SQLException;
    }

    interface Work<T> {
        T run(Connection con) throws SQLException, UserMessage;
    }

    private Sql() {
    }

    static <T> List<T> list(String sql, Reader<T> reader, Object... values) throws UserMessage {
        return with(con -> list(con, sql, reader, values));
    }

    static <T> List<T> list(Connection con, String sql, Reader<T> reader, Object... values) throws SQLException {
        try (PreparedStatement ps = fill(con.prepareStatement(sql), values); ResultSet rs = ps.executeQuery()) {
            List<T> rows = new ArrayList<>();
            while (rs.next()) {
                rows.add(reader.read(rs));
            }
            return rows;
        }
    }

    static int update(String sql, Object... values) throws UserMessage {
        return with(con -> update(con, sql, values));
    }

    static int update(Connection con, String sql, Object... values) throws SQLException {
        try (PreparedStatement ps = fill(con.prepareStatement(sql), values)) {
            return ps.executeUpdate();
        }
    }

    /** Runs the work and saves all of it, or none of it. */
    static <T> T transaction(Work<T> work) throws UserMessage {
        return with(con -> {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | UserMessage | RuntimeException e) {
                con.rollback();
                throw e;
            }
        });
    }

    static <T> T with(Work<T> work) throws UserMessage {
        try (Connection con = Database.connect()) {
            return work.run(con);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new UserMessage("This record is used by, or clashes with, another record.", e);
        } catch (SQLException e) {
            throw new UserMessage(Database.explain(e, Database.settings()), e);
        }
    }

    static LocalDateTime time(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null || text.length() < 19 ? null : LocalDateTime.parse(text.substring(0, 19), TIME);
    }

    static String text(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? "" : text;
    }

    private static PreparedStatement fill(PreparedStatement ps, Object... values) throws SQLException {
        try {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            return ps;
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
    }
}
