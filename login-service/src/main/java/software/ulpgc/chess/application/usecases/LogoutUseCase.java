package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.SessionStore;

public class LogoutUseCase implements UseCase {

    private static final String TOKEN = "token";
    private final SessionStore sessionStore;
    public LogoutUseCase(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    public Output execute(Input input) {
        String token = input.get(TOKEN);
        if (isBlank(token)) return UseCaseOutput.error(401, "missing token");
        return deleteAndRespond(token);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
    private Output deleteAndRespond(String token) {
        sessionStore.delete(token);
        return UseCaseOutput.json(200, "{\"status\":\"logged out\"}");
    }
}
