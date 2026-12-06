package vn.goalazo.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {}
    private static String setting(String key) {
        String value = System.getenv(key);
        return value != null && !value.isBlank() ? value : System.getProperty(key);
    }
    public static Connection open() throws SQLException {
        String url = setting("FOOTBALL_DB_URL");
        String user = setting("FOOTBALL_DB_USER");
        String password = setting("FOOTBALL_DB_PASSWORD");
        if (url == null || !url.startsWith("jdbc:sqlserver://") || user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new SQLException("Configure FOOTBALL_DB_URL, FOOTBALL_DB_USER and FOOTBALL_DB_PASSWORD.");
        }
        try { Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver"); }
        catch (ClassNotFoundException e) { throw new SQLException("Microsoft JDBC Driver is missing.", e); }
        Connection connection = DriverManager.getConnection(url, user, password);
        try (java.sql.Statement statement = connection.createStatement()) {
            if (!"QL_GIAIBONGDA_KHANHHOA".equalsIgnoreCase(connection.getCatalog())) {
                throw new SQLException("Select QL_GIAIBONGDA_KHANHHOA in databaseName.");
            }
            statement.execute("SET ARITHABORT ON; SET ANSI_WARNINGS ON; SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }
}
