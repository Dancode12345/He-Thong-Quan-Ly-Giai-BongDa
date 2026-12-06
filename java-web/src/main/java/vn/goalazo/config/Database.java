package vn.goalazo.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {}
    public static Connection open() throws SQLException {
        String url = System.getenv("FOOTBALL_DB_URL");
        String user = System.getenv("FOOTBALL_DB_USER");
        String password = System.getenv("FOOTBALL_DB_PASSWORD");
        if (url == null || !url.startsWith("jdbc:mysql:") || user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new SQLException("Configure FOOTBALL_DB_URL, FOOTBALL_DB_USER and FOOTBALL_DB_PASSWORD.");
        }
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { throw new SQLException("MySQL Connector/J is missing.", e); }
        return DriverManager.getConnection(url, user, password);
    }
}
