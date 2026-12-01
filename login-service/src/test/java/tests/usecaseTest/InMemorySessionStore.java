package tests.usecaseTest;

import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.ports.persistence.SessionStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Doble de MySqlSessionStore.
class InMemorySessionStore implements SessionStore {
    private final Map<String, Session> byToken = new HashMap<>();

    @Override
    public void save(Session session) {
        byToken.put(session.token(), session);
    }

    @Override
    public Optional<Session> find(String token) {
        return Optional.ofNullable(byToken.get(token));
    }

    @Override
    public void delete(String token) {
        byToken.remove(token);
    }

    int size() {
        return byToken.size();
    }
}
