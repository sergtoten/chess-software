package software.ulpgc.chess;

import java.io.File;
import java.time.Duration;

record Settings(int port, File dataDir, File lakeDir, Duration disconnectTimeout, Duration moveTimeout) {

    static Settings fromEnvironment() {
        return new Settings(
                Integer.parseInt(envOrDefault("PORT", "8080")),
                new File(envOrDefault("DATA_DIR", "games")),
                new File(envOrDefault("LAKE_DIR", "datalake")),
                seconds("DISCONNECT_TIMEOUT", "180"),
                seconds("MOVE_TIMEOUT", "180"));
    }

    private static Duration seconds(String name, String defaultValue) {
        return Duration.ofSeconds(Long.parseLong(envOrDefault(name, defaultValue)));
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value != null ? value : defaultValue;
    }
}
