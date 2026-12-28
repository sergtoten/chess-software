package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.rules.MartProjection;
import software.ulpgc.chess.application.ports.AnalyticsStore;
import software.ulpgc.chess.application.ports.MartSerializer;
import software.ulpgc.chess.application.ports.UserDirectory;
import software.ulpgc.chess.application.usecases.GetHistoryUseCase;
import software.ulpgc.chess.application.usecases.GetStatsUseCase;
import software.ulpgc.chess.application.usecases.support.MartProjector;
import software.ulpgc.chess.infrastructure.adapters.JavalinPlayerInput;
import software.ulpgc.chess.infrastructure.adapters.lake.FileEventLog;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlAnalyticsStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlUserDirectory;
import software.ulpgc.chess.infrastructure.adapters.serializer.MartJsonSerializer;

import java.sql.SQLException;

public class Main {

    static void main() throws SQLException {
        Settings settings = Settings.fromEnvironment();
        AnalyticsStore store = MySqlAnalyticsStore.createWith(settings.dbUrl(), settings.dbUser(), settings.dbPassword());
        UserDirectory directory = MySqlUserDirectory.createWith(settings.usersDbUrl(), settings.dbUser(), settings.dbPassword());
        Javalin.create(config -> init(config, settings, store, directory)).start(settings.port());
    }

    private static void init(JavalinConfig config, Settings settings, AnalyticsStore store, UserDirectory directory) {
        MartSerializer serializer = new MartJsonSerializer();
        MartProjector projector = new MartProjector(new FileEventLog(settings.lakeDir()), store, new MartProjection());
        UseCase history = new GetHistoryUseCase(projector, store, directory, serializer);
        UseCase stats = new GetStatsUseCase(projector, store, serializer);

        routes(config, history, stats);
    }

    private static void routes(JavalinConfig config, UseCase history, UseCase stats) {
        config.routes.get("/history", c -> execute(c, history));
        config.routes.get("/stats", c -> execute(c, stats));
    }

    private static void execute(Context context, UseCase operation) {
        UseCase.Output output = operation.execute(new JavalinPlayerInput(context));
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
    }
}
