package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.security.TokenGenerator;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.usecases.support.Authenticator;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

public class LoginUseCase implements UseCase {

    static final String USERNAME = "username";
    static final String PASSWORD = "password";

    private final Authenticator authenticator;
    private final TokenGenerator tokenGenerator;
    private final SessionStore sessionStore;
    private final Clock clock;

    public LoginUseCase(Authenticator authenticator, TokenGenerator tokenGenerator, SessionStore sessionStore, Clock clock) {
        this.authenticator = authenticator;
        this.tokenGenerator = tokenGenerator;
        this.sessionStore = sessionStore;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String username = input.get(USERNAME);
        String password = input.get(PASSWORD);
        if (isBlank(username) || isBlank(password)) return Failure.MISSING_CREDENTIALS.output();
        return authenticator.authenticate(username, password)
                .map(this::startSession)
                .orElseGet(Failure.INVALID_CREDENTIALS::output);
    }

    private Output startSession(StoredCredentials credentials) {
        return saveAndRespond(Session.start(tokenGenerator.generate(), credentials.userId(), clock.now()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Output saveAndRespond(Session session) {
        sessionStore.save(session);
        return UseCaseOutput.json(200, "{\"token\":\"" + session.token() + "\",\"userId\":\"" + session.userId() + "\"}");
    }
}
