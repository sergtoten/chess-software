package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.SessionStore;

public class LogoutUseCase implements UseCase {

    private final SessionStore sessionStore;
    static final String TOKEN = "token";
    public LogoutUseCase(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    public Output execute(Input input) {
        String token = input.get(TOKEN);
        if (isBlank(token)) return UseCaseOutput.error(400, "missing token");
        sessionStore.delete(token);
        return UseCaseOutput.json(200, "{\"status\":\"logged out\"}");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
