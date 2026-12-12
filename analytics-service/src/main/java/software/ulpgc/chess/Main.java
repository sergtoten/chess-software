package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.MartProjection;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.MartSerializer;
import software.ulpgc.chess.application.ports.UserDirectory;
import software.ulpgc.chess.application.usecases.GetHistoryUseCase;
import software.ulpgc.chess.application.usecases.GetStatsUseCase;
import software.ulpgc.chess.application.usecases.MartProjector;
import software.ulpgc.chess.infrastructure.adapters.JavalinPlayerInput;
import software.ulpgc.chess.infrastructure.adapters.lake.FileEventLog;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlAnalyticsStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlUserDirectory;
import software.ulpgc.chess.infrastructure.adapters.serializer.MartJsonSerializer;

import java.io.File;
import java.sql.SQLException;

public class Main {

    static void main() throws SQLException {
        int port = Integer.parseInt(envOrDefault("PORT", "8085"));
        File lakeDir = new File(envOrDefault("LAKE_DIR", "datalake"));
        String dbUrl = requiredEnv("DB_URL");
        String usersDbUrl = requiredEnv("USERS_DB_URL");
        String dbUser = requiredEnv("DB_USER");
        String dbPassword = requiredEnv("DB_PASSWORD");

        AnalyticsStore store = MySqlAnalyticsStore.createWith(dbUrl, dbUser, dbPassword);
        UserDirectory directory = MySqlUserDirectory.createWith(usersDbUrl, dbUser, dbPassword);
        MartSerializer serializer = new MartJsonSerializer();

        MartProjector projector = new MartProjector(new FileEventLog(lakeDir), store, new MartProjection());
        UseCase history = new GetHistoryUseCase(projector, store, directory, serializer);
        UseCase stats = new GetStatsUseCase(projector, store, serializer);

        Javalin.create(config -> {
            config.routes.get("/history", c -> execute(c, history));
            config.routes.get("/stats", c -> execute(c, stats));
        }).start(port);
    }

    private static void execute(Context context, UseCase operation) {
        UseCase.Output output = operation.execute(new JavalinPlayerInput(context));
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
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
