package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.UserStore;
import software.ulpgc.chess.application.usecases.RegisterUserUseCase;
import software.ulpgc.chess.infrastructure.adapters.JavalinFormInput;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlUserStore;
import software.ulpgc.chess.infrastructure.adapters.security.BCryptPasswordHasher;
import software.ulpgc.chess.infrastructure.adapters.system.SystemClock;

import java.sql.SQLException;

public class Main {

    static void main() throws SQLException {
        Settings settings = Settings.fromEnvironment();
        UserStore store = MySqlUserStore.createWith(settings.dbUrl(), settings.dbUser(), settings.dbPassword());
        Javalin.create(config -> init(config, store)).start(settings.port());
    }

    private static void init(JavalinConfig config, UserStore store) {
        UseCase register = new RegisterUserUseCase(new BCryptPasswordHasher(), store, new SystemClock());

        routes(config, register);
    }

    private static void routes(JavalinConfig config, UseCase register) {
        config.routes.post("/register", c -> execute(c, register));
    }

    private static void execute(Context context, UseCase operation) {
        UseCase.Output output = operation.execute(new JavalinFormInput(context));
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
    }
}
