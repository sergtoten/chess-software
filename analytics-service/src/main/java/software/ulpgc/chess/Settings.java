package software.ulpgc.chess;

import java.io.File;

record Settings(int port, File lakeDir, String dbUrl, String usersDbUrl, String dbUser, String dbPassword) {

    static Settings fromEnvironment() {
        return new Settings(
                Integer.parseInt(envOrDefault("PORT", "8085")),
                new File(envOrDefault("LAKE_DIR", "datalake")),
                requiredEnv("DB_URL"),
                requiredEnv("USERS_DB_URL"),
                requiredEnv("DB_USER"),
                requiredEnv("DB_PASSWORD"));
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value != null ? value : defaultValue;
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Falta la variable de entorno " + name);
        return value;
    }
}
