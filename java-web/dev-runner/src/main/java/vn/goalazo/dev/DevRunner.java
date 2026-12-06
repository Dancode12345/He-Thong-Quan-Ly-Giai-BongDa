package vn.goalazo.dev;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.scan.StandardJarScanner;
import java.io.*;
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
        int port = Integer.parseInt(args[1]);
        if (port < 1024 || port > 65535) throw new IllegalArgumentException("Choose a port from 1024 to 65535.");
        Path war = project.resolve("target/football.war");
        if (!Files.isRegularFile(war)) throw new IOException("Missing target/football.war; build the main project first.");
        Path runtime = project.resolve("dev-runner/target/runtime");
        Files.createDirectories(runtime);
        Path instance = Files.createTempDirectory(runtime, "tomcat-");
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(instance.toString());
        tomcat.setPort(port);
        tomcat.getConnector().setProperty("address", "127.0.0.1");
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
            if (!context.getState().isAvailable()) throw new IllegalStateException("WAR deployment failed. See Tomcat logs.");
            System.out.println("\nGOALAZO: http://127.0.0.1:" + port + "/football/");
            System.out.println("Health:  http://127.0.0.1:" + port + "/football/api/health");
            if (!configured()) System.out.println("MySQL not configured. Home is available; data pages require DB settings and schema.");
            System.out.println("Press Ctrl+C to stop.");
            tomcat.getServer().await();
        } finally { stop.run(); }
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
        if (!configured()) throw new IllegalStateException("Set MySQL URL, user and password in config.local.properties or environment first.");
        String url = System.getProperty("FOOTBALL_DB_URL");
        if (!url.startsWith("jdbc:mysql:")) throw new IllegalArgumentException("Use a MySQL JDBC URL.");
        // This tool is explicitly invoked, and works only on the pre-created database selected in the JDBC URL.
        try (Connection conn = DriverManager.getConnection(url, System.getProperty("FOOTBALL_DB_USER"), System.getProperty("FOOTBALL_DB_PASSWORD"))) {
            if (conn.getCatalog() == null || conn.getCatalog().isBlank()) throw new SQLException("Choose an existing database in the JDBC URL.");
            for (String name : List.of("01_schema.sql","02_seed_demo.sql")) {
                String sql = Files.readString(project.resolve("sql").resolve(name), StandardCharsets.UTF_8);
                // These versioned starter scripts contain no semicolons inside quoted literals.
                // Fail closed rather than executing ambiguous statements if future scripts add such literals.
                List<String> statements = splitSql(sql);
                try (Statement statement = conn.createStatement()) {
                    statement.setQueryTimeout(30);
                    for (String part : statements) {
                        String upper = part.toUpperCase(Locale.ROOT);
                        if (upper.startsWith("CREATE DATABASE ") || upper.startsWith("USE ")) continue;
                        statement.execute(part);
                    }
                } catch (SQLException e) {
                    try (Statement rollback = conn.createStatement()) { rollback.execute("ROLLBACK"); } catch (SQLException ignored) {}
                    throw e;
                }
                System.out.println("Applied " + name);
            }
            System.out.println("Schema and demo data initialized in the selected database. Existing rows were not reset.");
        }
    }

    // Handles the SQL syntax used in the checked-in schema/seed (quoted strings, escaped/doubled quotes,
    // backticks, line comments); stored routines / DELIMITER scripts must use a real migration tool.
    static List<String> splitSql(String sql) {
        List<String> result = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        char quote = 0;
        for (int i=0;i<sql.length();i++) {
            char ch=sql.charAt(i);
            if (quote != 0) {
                buffer.append(ch);
                if (ch=='\\' && i+1<sql.length()) buffer.append(sql.charAt(++i));
                else if (ch==quote) {
                    if (i+1<sql.length() && sql.charAt(i+1)==quote) buffer.append(sql.charAt(++i));
                    else quote=0;
                }
            } else if (ch=='\'' || ch=='"' || ch=='`') { quote=ch; buffer.append(ch); }
            else if (ch=='-' && i+2<sql.length() && sql.charAt(i+1)=='-' && Character.isWhitespace(sql.charAt(i+2))) {
                while (i+1<sql.length() && sql.charAt(i+1)!='\n') i++;
                buffer.append('\n');
            } else if (ch==';') {
                String part=buffer.toString().trim();
                if (!part.isEmpty()) result.add(part);
                buffer.setLength(0);
            } else buffer.append(ch);
        }
        if (quote!=0) throw new IllegalArgumentException("Unterminated SQL quote.");
        String tail=buffer.toString().trim();
        if (!tail.isEmpty()) result.add(tail);
        return result;
    }
}
