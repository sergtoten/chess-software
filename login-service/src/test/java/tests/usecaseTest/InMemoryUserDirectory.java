package tests.usecaseTest;

import software.ulpgc.chess.application.ports.persistence.UserDirectory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Doble de MySqlUserDirectory.
class InMemoryUserDirectory implements UserDirectory {
    private final Map<String, String> usernamesById = new HashMap<>();

    void add(String userId, String username) {
        usernamesById.put(userId, username);
    }

    @Override
    public Optional<String> usernameOf(String userId) {
        return Optional.ofNullable(usernamesById.get(userId));
    }
}
