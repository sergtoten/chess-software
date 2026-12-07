package tests.usecaseTest;

import software.ulpgc.chess.application.ports.UserDirectory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doble de la tabla users: id → nombre. */
class InMemoryUserDirectory implements UserDirectory {

    private final Map<String, String> names = new HashMap<>();

    void add(String userId, String username) {
        names.put(userId, username);
    }

    @Override
    public Optional<String> usernameOf(String userId) {
        return Optional.ofNullable(names.get(userId));
    }
}
