package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.persistence.UserDirectory;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.usecases.input.TokenReader;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

import java.util.Optional;

public class VerifySessionUseCase implements UseCase {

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
        Optional<String> token = TokenReader.from(input);
        if (token.isEmpty()) return Failure.MISSING_TOKEN.output();
        Optional<Session> session = sessionStore.find(token.get());
        if (session.isEmpty()) return Failure.INVALID_SESSION.output();
        if (session.get().isExpiredAt(clock.now())) return deleteAndRespond(token.get());
        return respond(session.get().userId());
    }

    private Output deleteAndRespond(String token) {
        sessionStore.delete(token);
        return Failure.INVALID_SESSION.output();
    }

    private Output respond(String userId) {
        return userDirectory.usernameOf(userId)
                .map(username -> sessionOutput(userId, username))
                .orElseGet(Failure.INVALID_SESSION::output);
    }

    private static UseCaseOutput sessionOutput(String userId, String username) {
        return UseCaseOutput.json(200, "{\"userId\":\"" + userId + "\",\"username\":\"" + username + "\"}");
    }
}
