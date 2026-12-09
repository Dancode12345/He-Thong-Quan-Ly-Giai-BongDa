package vn.goalazo.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class Database {
    private static final Logger LOG = Logger.getLogger(Database.class.getName());
    private static HikariDataSource pool;
    private Database() {}

    private static String setting(String key) {
        String value = System.getenv(key);
        return value != null && !value.isBlank() ? value : System.getProperty(key);
    }

    private static synchronized HikariDataSource dataSource() throws SQLException {
        if (pool != null && !pool.isClosed()) return pool;
        String url = setting("FOOTBALL_DB_URL");
        String user = setting("FOOTBALL_DB_USER");
        String password = setting("FOOTBALL_DB_PASSWORD");
        if (url == null || !url.startsWith("jdbc:sqlserver://") || user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new SQLException("Configure FOOTBALL_DB_URL, FOOTBALL_DB_USER and FOOTBALL_DB_PASSWORD.");
        }
        try {
            HikariConfig config = new HikariConfig();
            config.setPoolName("goalazo-jdbc");
            config.setDriverClassName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            config.setJdbcUrl(url);
            config.setUsername(user);
            config.setPassword(password);
            config.setMaximumPoolSize(4);
            config.setMinimumIdle(0);
            config.setConnectionTimeout(12000);
            config.setValidationTimeout(3000);
            config.setIdleTimeout(120000);
            config.setMaxLifetime(600000);
            config.setInitializationFailTimeout(-1);
            config.setCatalog("QL_GIAIBONGDA_KHANHHOA");
            config.setConnectionInitSql("SET ARITHABORT ON; SET ANSI_WARNINGS ON; SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;");
            pool = new HikariDataSource(config);
            return pool;
        } catch (RuntimeException e) {
            throw new SQLException("Unable to initialize JDBC pool.", e);
        }
    }

    public static Connection open() throws SQLException {
        long start = System.nanoTime();
        try {
            Connection connection = dataSource().getConnection();
            long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (millis >= 1000) LOG.info("Slow JDBC checkout: " + millis + "ms");
            return connection;
        } catch (SQLException e) {
            LOG.warning("JDBC checkout failed; SQLState=" + e.getSQLState() + "; vendorCode=" + e.getErrorCode());
            throw e;
        }
    }

    public static synchronized void closePool() {
        if (pool != null) {
            pool.close();
            pool = null;
        }
    }
}
