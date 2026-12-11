package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;
import software.ulpgc.chess.application.ports.persistence.SessionStore;
import software.ulpgc.chess.application.ports.security.PasswordVerifier;
import software.ulpgc.chess.application.ports.security.TokenGenerator;
import software.ulpgc.chess.application.ports.system.Clock;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class LoginUseCase implements UseCase {

    static final String USERNAME = "username";
    static final String PASSWORD = "password";
    static final int MAX_PASSWORD_BYTES = 72;
    static final String INVALID_CREDENTIALS = "invalid username or password";
    private static final String DUMMY_HASH = "$2a$12$/B40tqf7jjRHWOphaw.Yee.Omf.JY.FKZ8MBPH1qmhoStZ3Hyp.n6";

    private final CredentialStore credentialStore;
    private final PasswordVerifier passwordVerifier;
    private final TokenGenerator tokenGenerator;
    private final SessionStore sessionStore;
    private final Clock clock;

    public LoginUseCase(CredentialStore credentialStore, PasswordVerifier passwordVerifier,
                        TokenGenerator tokenGenerator, SessionStore sessionStore, Clock clock) {
        this.credentialStore = credentialStore;
        this.passwordVerifier = passwordVerifier;
        this.tokenGenerator = tokenGenerator;
        this.sessionStore = sessionStore;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String username = input.get(USERNAME);
        String password = input.get(PASSWORD);
        if (isBlank(username) || isBlank(password)) return UseCaseOutput.error(400, "missing username or password");
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) return invalid();

        Optional<StoredCredentials> stored = credentialStore.findByUsername(username);
        boolean matches = passwordMatches(password, stored);
        if (stored.isEmpty() || !matches) return invalid();

        Session session = Session.start(tokenGenerator.generate(), stored.get().userId(), clock.now());
        return saveAndRespond(session);
    }

    private boolean passwordMatches(String password, Optional<StoredCredentials> stored) {
        String hash = stored.map(StoredCredentials::passwordHash).orElse(DUMMY_HASH);
        return passwordVerifier.matches(password, hash);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Output invalid() {
        return UseCaseOutput.error(401, INVALID_CREDENTIALS);
    }

    private Output saveAndRespond(Session session) {
        sessionStore.save(session);
        return UseCaseOutput.json(200, "{\"token\":\"" + session.token() + "\",\"userId\":\"" + session.userId() + "\"}");
    }
}
