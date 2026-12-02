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
        if (found.isEmpty()) return UseCaseOutput.error(401, "invalid or expired session");
        Session session = found.get();
        if (session.isExpiredAt(clock.now())) {
            sessionStore.delete(token);
            return UseCaseOutput.error(401, "invalid or expired session");
        }
        Optional<String> nameFound = userDirectory.usernameOf(session.userId());
        if (nameFound.isEmpty()) return UseCaseOutput.error(401, "invalid or expired session");
        String username = nameFound.get();
        return UseCaseOutput.json(200, "{\"userId\":\"" + session.userId() + "\",\"username\":\"" + username + "\"}");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
