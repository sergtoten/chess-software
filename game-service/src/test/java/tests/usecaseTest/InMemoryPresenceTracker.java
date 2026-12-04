package tests.usecaseTest;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

class InMemoryPresenceTracker implements PresenceTracker {
    private final Map<String, Instant> seen = new HashMap<>();

    @Override
    public void touch(String gameId, Color color, Instant now) {
        seen.put(gameId + "-" + color, now);
    }

    @Override
    public Optional<Instant> lastSeen(String gameId, Color color) {
        return Optional.ofNullable(seen.get(gameId + "-" + color));
    }
}
