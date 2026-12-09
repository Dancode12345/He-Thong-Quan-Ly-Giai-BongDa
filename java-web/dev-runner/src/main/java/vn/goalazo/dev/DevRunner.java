package vn.goalazo.dev;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.scan.StandardJarScanner;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DevRunner {
    private static final List<String> DB_KEYS = List.of("FOOTBALL_DB_URL","FOOTBALL_DB_USER","FOOTBALL_DB_PASSWORD");
    private DevRunner() {}

    public static void main(String[] args) throws Exception {
        Path project = Path.of(args[0]).toAbsolutePath().normalize();
        loadSettings(project);
        String mode = args[2];
        if ("init".equals(mode)) { initializeDatabase(project); return; }
        if (!"serve".equals(mode)) throw new IllegalArgumentException("Unknown runner mode.");
        int port = selectPort(args[1]);
        Path war = project.resolve("target/football.war");
        if (!Files.isRegularFile(war)) throw new IOException("Missing target/football.war; build the main project first.");
        Path runtime = project.resolve("dev-runner/target/runtime");
        Files.createDirectories(runtime);
        Path instance = Files.createTempDirectory(runtime, "tomcat-");
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(instance.toString());
        tomcat.setPort(port);
        var connector = tomcat.getConnector();
        connector.setProperty("address", "127.0.0.1");
        tomcat.getHost().setAppBase(instance.resolve("webapps").toString());
        Files.createDirectories(instance.resolve("webapps"));
        tomcat.getHost().setAutoDeploy(false);
        Context context = tomcat.addWebapp("/football", war.toString());
        context.setParentClassLoader(DevRunner.class.getClassLoader());
        // Scan the deployed WAR's libraries and annotations. Avoid scanning the Maven launcher classpath.
        if (context.getJarScanner() instanceof StandardJarScanner scanner) scanner.setScanClassPath(false);
        AtomicBoolean closed = new AtomicBoolean(false);
        Runnable stop = () -> {
            if (!closed.compareAndSet(false,true)) return;
            try { tomcat.stop(); } catch (Exception ignored) {}
            try { tomcat.destroy(); } catch (Exception ignored) {}
            try (var paths = Files.walk(instance)) {
                paths.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) {} });
            } catch (IOException ignored) {}
        };
        Thread hook = new Thread(stop, "football-shutdown");
        Runtime.getRuntime().addShutdownHook(hook);
        try {
            tomcat.start();
            if (!connector.getState().isAvailable() || connector.getLocalPort() <= 0) {
                throw new IOException("Tomcat could not listen on port " + port + ". Stop the old server and run again.");
            }
            if (!context.getState().isAvailable()) throw new IllegalStateException("WAR deployment failed. See Tomcat logs.");
            System.out.println("\nGOALAZO: http://127.0.0.1:" + connector.getLocalPort() + "/football/");
            System.out.println("Health:  http://127.0.0.1:" + connector.getLocalPort() + "/football/api/health");
            if (!configured()) System.out.println("SQL Server not configured. Home is available; data pages require DB settings and schema.");
            System.out.println("Press Ctrl+C to stop.");
            tomcat.getServer().await();
        } finally { stop.run(); }
    }

    /** Prefer the familiar port, then nearby ports; never stop unrelated processes. */
    private static int selectPort(String requested) throws IOException {
        if ("auto".equalsIgnoreCase(requested)) {
            for (int candidate = 8080; candidate <= 8099; candidate++) {
                try (ServerSocket probe = new ServerSocket()) {
                    probe.setReuseAddress(false);
                    probe.bind(new InetSocketAddress("127.0.0.1", candidate));
                    if (candidate != 8080) System.out.println("Port 8080 is busy or unavailable; using " + candidate + " automatically.");
                    return candidate;
                } catch (IOException unavailable) {
                    // Occupied or reserved by the OS: try the next port.
                }
            }
            // Let the OS assign an ephemeral port if the entire preferred range is unavailable.
            System.out.println("Ports 8080-8099 are unavailable; selecting an available port automatically.");
            return 0;
        }
        int port = Integer.parseInt(requested);
        if (port < 1024 || port > 65535) throw new IllegalArgumentException("Choose a port from 1024 to 65535, or auto.");
        return port;
    }

    private static void loadSettings(Path project) throws IOException {
        Properties props = new Properties();
        Path file = project.resolve("config.local.properties");
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { props.load(reader); }
        }
        for (String key : DB_KEYS) {
            String env = System.getenv(key);
            String value = env != null && !env.isBlank() ? env : props.getProperty(key);
            if (value != null && !value.isBlank()) System.setProperty(key, value);
        }
    }

    private static boolean configured() {
        return DB_KEYS.stream().allMatch(key -> !System.getProperty(key,"").isBlank());
    }

    private static void initializeDatabase(Path project) throws IOException, SQLException {
        if (!configured()) throw new IllegalStateException("Set SQL Server JDBC URL, user and password in config.local.properties or environment first.");
        String url = System.getProperty("FOOTBALL_DB_URL");
        if (!url.startsWith("jdbc:sqlserver://")) throw new IllegalArgumentException("Use a SQL Server JDBC URL.");
        try (Connection conn = DriverManager.getConnection(url, System.getProperty("FOOTBALL_DB_USER"), System.getProperty("FOOTBALL_DB_PASSWORD"))) {
            String catalog = conn.getCatalog();
            if (!"QL_GIAIBONGDA_KHANHHOA".equalsIgnoreCase(catalog)) {
                throw new SQLException("Select QL_GIAIBONGDA_KHANHHOA in databaseName.");
            }
            for (String name : List.of("01_schema.sql","02_seed_demo.sql","06_competition_profile.sql","07_results_review.sql")) {
                String sql = Files.readString(project.resolve("sql").resolve(name), StandardCharsets.UTF_8);
                // GO is a client batch separator; keep local variables and transactions together.
                for (String batch : sql.split("(?im)^\\h*GO\\h*(?:--[^\\r\\n]*)?\\r?$")) {
                    if (batch.isBlank()) continue;
                    try (Statement statement = conn.createStatement()) {
                        statement.setQueryTimeout(60);
                        statement.execute(batch);
                        while (statement.getMoreResults() || statement.getUpdateCount() != -1) { /* drain results */ }
                    } catch (SQLException e) {
                        try (Statement rollback = conn.createStatement()) { rollback.execute("IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;"); } catch (SQLException ignored) {}
                        throw e;
                    }
                }
                System.out.println("Applied " + name);
            }
            System.out.println("SQL Server schema and demo initialized in " + catalog + ". Existing records were not reset.");
        }
    }
}
