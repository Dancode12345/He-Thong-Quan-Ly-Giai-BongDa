package vn.goalazo.dao;

import vn.goalazo.config.Database;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// For starter read-only tables. Feature owners should add typed models and DAOs in their own package.
public final class ReadDao {
    public List<List<String>> select(String sql, Long seasonId) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        try (Connection connection = Database.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            if (seasonId != null) statement.setLong(1, seasonId);
            statement.setMaxRows(500);
            statement.setQueryTimeout(10);
            try (ResultSet rs = statement.executeQuery()) {
                int count = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    List<String> row = new ArrayList<>(count);
                    for (int i=1; i<=count; i++) {
                        String value = rs.getString(i);
                        row.add(value == null || value.isBlank() ? "—" : value);
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
