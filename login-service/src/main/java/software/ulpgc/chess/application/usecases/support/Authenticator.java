package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;
import software.ulpgc.chess.application.ports.security.PasswordVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class Authenticator {

    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String DUMMY_HASH = "$2a$12$/B40tqf7jjRHWOphaw.Yee.Omf.JY.FKZ8MBPH1qmhoStZ3Hyp.n6";

    private final CredentialStore credentialStore;
    private final PasswordVerifier passwordVerifier;

    public Authenticator(CredentialStore credentialStore, PasswordVerifier passwordVerifier) {
        this.credentialStore = credentialStore;
        this.passwordVerifier = passwordVerifier;
    }

    public Optional<StoredCredentials> authenticate(String username, String password) {
        if (isTooLong(password)) return Optional.empty();
        Optional<StoredCredentials> stored = credentialStore.findByUsername(username);
        return passwordMatches(password, stored) ? stored : Optional.empty();
    }

    private boolean passwordMatches(String password, Optional<StoredCredentials> stored) {
        String hash = stored.map(StoredCredentials::passwordHash).orElse(DUMMY_HASH);
        return passwordVerifier.matches(password, hash);
    }

    private static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}
