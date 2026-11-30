package tests.usecaseTest;

import software.ulpgc.chess.application.model.User;
import software.ulpgc.chess.application.ports.persistence.UserStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Doble de MySqlUserStore: el username es único, como el UNIQUE de la tabla users.
class InMemoryUserStore implements UserStore {
    record Saved(User user, String passwordHash) {}

    private final Map<String, Saved> byUsername = new HashMap<>();

    @Override
    public boolean save(User user, String passwordHash) {
        return byUsername.putIfAbsent(user.username(), new Saved(user, passwordHash)) == null;
    }

    Optional<Saved> find(String username) {
        return Optional.ofNullable(byUsername.get(username));
    }

    int size() {
        return byUsername.size();
    }
}
