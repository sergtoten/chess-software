package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.persistence.UserDirectory;
import software.ulpgc.chess.application.ports.system.Clock;

import java.util.Optional;

public class VerifySessionUseCase implements UseCase {

    private static final String TOKEN = "token";
    private final SessionStore sessionStore;
    private final UserDirectory userDirectory;
    private final Clock clock;

    public VerifySessionUseCase(SessionStore sessionStore, Clock clock, UserDirectory userDirectory) {
        this.sessionStore = sessionStore;
        this.clock = clock;
        this.userDirectory = userDirectory;
    }

    @Override
    public Output execute(Input input) {
        String token = input.get(TOKEN);
        if (isBlank(token)) return UseCaseOutput.error(401, "missing token");
        Optional<Session> found = sessionStore.find(token);
        if (found.isEmpty()) return invalid();
        Session session = found.get();
        if (session.isExpiredAt(clock.now())) return deleteAndRespond(token);
        Optional<String> nameFound = userDirectory.usernameOf(session.userId());
        if (nameFound.isEmpty()) return invalid();
        String username = nameFound.get();
        return UseCaseOutput.json(200, "{\"userId\":\"" + session.userId() + "\",\"username\":\"" + username + "\"}");
    }

    private Output deleteAndRespond(String token) {
        sessionStore.delete(token);
        return invalid();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static Output invalid() {
        return UseCaseOutput.error(401, "invalid or expired session");
    }

}
