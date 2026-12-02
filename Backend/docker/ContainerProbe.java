import java.net.HttpURLConnection;
import java.net.URI;
import java.sql.DriverManager;
import java.util.Properties;


public final class ContainerProbe {
    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) System.exit(2);
        switch (args[0]) {
            case "db" -> {
                if (!waitForDatabase()) System.exit(11);
            }
            case "health" -> {
                if (!healthy()) System.exit(1);
            }
            default -> System.exit(2);
        }
    }

    private static boolean waitForDatabase() throws InterruptedException {
        String profile = env("SPRING_PROFILES_ACTIVE", "docker");
        String fallback = "jdbc:postgresql://" + env("DB_HOST", "database") + ":"
                + env("DB_PORT", "5432") + "/" + env("DB_NAME", "beneficiarios");
        if ("docker".equals(profile)) fallback += "?sslmode=disable";
        String url = env("DB_URL", fallback);
        Properties props = new Properties();
        props.setProperty("user", env("DB_USER", "beneficiarios"));
        props.setProperty("password", env("DB_PASSWORD", ""));
        props.setProperty("connectTimeout", "3");
        props.setProperty("socketTimeout", "3");
        DriverManager.setLoginTimeout(4);
        int attempts = Math.max(1, Math.min(120, Integer.parseInt(env("DB_WAIT_ATTEMPTS", "60"))));
        for (int i = 1; i <= attempts; i++) {
            try (var connection = DriverManager.getConnection(url, props);
                 var statement = connection.createStatement()) {
                statement.setQueryTimeout(3);
                try (var result = statement.executeQuery("SELECT 1")) {
                    if (result.next() && result.getInt(1) == 1) {
                        System.out.println("[container] PostgreSQL conectado y autenticado.");
                        return true;
                    }
                }
            } catch (java.sql.SQLException e) {

                System.err.println("[container] PostgreSQL pendiente (" + i + "/" + attempts
                        + "), SQLState=" + e.getSQLState());

                if (e.getSQLState() != null && e.getSQLState().startsWith("28")) return false;
            }
            if (i < attempts) Thread.sleep(1000);
        }
        return false;
    }

    private static boolean healthy() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create("http://127.0.0.1:"
                    + env("PORT", "8080") + "/actuator/health").toURL().openConnection();
            connection.setConnectTimeout(2000);
            connection.setReadTimeout(2000);
            connection.setInstanceFollowRedirects(false);
            return connection.getResponseCode() == 200;
        } catch (Exception e) {
            return false;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
