package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.persistence.UserDirectory;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.usecases.LoginUseCase;
import software.ulpgc.chess.application.usecases.LogoutUseCase;
import software.ulpgc.chess.application.usecases.VerifySessionUseCase;
import software.ulpgc.chess.application.usecases.support.Authenticator;
import software.ulpgc.chess.infrastructure.adapters.JavalinBearerInput;
import software.ulpgc.chess.infrastructure.adapters.JavalinFormInput;
import software.ulpgc.chess.infrastructure.adapters.JavalinSessionHeaders;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlCredentialStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlSessionStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.MySqlUserDirectory;
import software.ulpgc.chess.infrastructure.adapters.security.BCryptPasswordVerifier;
import software.ulpgc.chess.infrastructure.adapters.security.SecureRandomTokenGenerator;
import software.ulpgc.chess.infrastructure.adapters.system.SystemClock;

import java.sql.SQLException;

public class Main {

    static void main() throws SQLException {
        Settings settings = Settings.fromEnvironment();
        CredentialStore credentials = MySqlCredentialStore.createWith(settings.dbUrl(), settings.dbUser(), settings.dbPassword());
        SessionStore sessions = MySqlSessionStore.createWith(settings.dbUrl(), settings.dbUser(), settings.dbPassword());
        UserDirectory directory = MySqlUserDirectory.createWith(settings.dbUrl(), settings.dbUser(), settings.dbPassword());
        Javalin.create(config -> init(config, credentials, sessions, directory)).start(settings.port());
    }

    private static void init(JavalinConfig config, CredentialStore credentials, SessionStore sessions, UserDirectory directory) {
        Clock clock = new SystemClock();
        Authenticator authenticator = new Authenticator(credentials, new BCryptPasswordVerifier());
        UseCase login = new LoginUseCase(authenticator, new SecureRandomTokenGenerator(), sessions, clock);
        UseCase logout = new LogoutUseCase(sessions);
        UseCase verify = new VerifySessionUseCase(sessions, clock, directory);

        routes(config, login, logout, verify);
    }

    private static void routes(JavalinConfig config, UseCase login, UseCase logout, UseCase verify) {
        config.routes.post("/login", c -> execute(c, login, new JavalinFormInput(c)));
        config.routes.post("/logout", c -> execute(c, logout, new JavalinBearerInput(c)));
        config.routes.get("/session", c -> verifySession(c, verify));
    }

    private static void verifySession(Context context, UseCase verify) {
        UseCase.Output output = execute(context, verify, new JavalinBearerInput(context));
        if (output.status() == 200) JavalinSessionHeaders.add(context, output.result());
    }

    private static UseCase.Output execute(Context context, UseCase operation, UseCase.Input input) {
        UseCase.Output output = operation.execute(input);
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
        return output;
    }
}
