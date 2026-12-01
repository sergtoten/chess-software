package tests.usecaseTest;

import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Doble de MySqlCredentialStore: usuarios preparados por el test.
class InMemoryCredentialStore implements CredentialStore {
    private final Map<String, StoredCredentials> byUsername = new HashMap<>();

    void add(String username, String userId, String passwordHash) {
        byUsername.put(username, new StoredCredentials(userId, passwordHash));
    }

    @Override
    public Optional<StoredCredentials> findByUsername(String username) {
        return Optional.ofNullable(byUsername.get(username));
    }
}
