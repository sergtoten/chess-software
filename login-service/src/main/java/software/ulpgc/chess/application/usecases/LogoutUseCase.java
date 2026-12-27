package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.usecases.input.TokenReader;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

import java.util.Optional;

public class LogoutUseCase implements UseCase {

    private final SessionStore sessionStore;

    public LogoutUseCase(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> token = TokenReader.from(input);
        if (token.isEmpty()) return Failure.MISSING_TOKEN.output();
        return deleteAndRespond(token.get());
    }

    private Output deleteAndRespond(String token) {
        sessionStore.delete(token);
        return UseCaseOutput.json(200, "{\"status\":\"logged out\"}");
    }
}
