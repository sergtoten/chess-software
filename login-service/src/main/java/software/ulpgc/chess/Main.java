package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.persistence.UserDirectory;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.usecases.LoginUseCase;
import software.ulpgc.chess.application.usecases.LogoutUseCase;
import software.ulpgc.chess.application.usecases.VerifySessionUseCase;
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
        int port = Integer.parseInt(envOrDefault("PORT", "8083"));
        String url = requiredEnv("DB_URL");
        String dbUser = requiredEnv("DB_USER");
        String dbPassword = requiredEnv("DB_PASSWORD");

        CredentialStore credentials = MySqlCredentialStore.createWith(url, dbUser, dbPassword);
        SessionStore sessions = MySqlSessionStore.createWith(url, dbUser, dbPassword);
        UserDirectory directory = MySqlUserDirectory.createWith(url, dbUser, dbPassword);
        Clock clock = new SystemClock();

        UseCase login = new LoginUseCase(credentials, new BCryptPasswordVerifier(),
                new SecureRandomTokenGenerator(), sessions, clock);
        UseCase logout = new LogoutUseCase(sessions);
        UseCase verify = new VerifySessionUseCase(sessions, clock, directory);

        Javalin.create(config -> {
            config.routes.post("/login", c -> execute(c, login, new JavalinFormInput(c)));
            config.routes.post("/logout", c -> execute(c, logout, new JavalinBearerInput(c)));
            config.routes.get("/session", c -> {
                UseCase.Output output = execute(c, verify, new JavalinBearerInput(c));
                if (output.status() == 200) JavalinSessionHeaders.add(c, output.result());
            });
        }).start(port);
    }

    private static UseCase.Output execute(Context context, UseCase operation, UseCase.Input input) {
        UseCase.Output output = operation.execute(input);
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
        return output;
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
