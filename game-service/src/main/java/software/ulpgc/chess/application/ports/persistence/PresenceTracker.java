package software.ulpgc.chess.application.ports.persistence;

import software.ulpgc.chess.application.model.board.Color;

import java.time.Instant;
import java.util.Optional;

public interface PresenceTracker {
    void touch(String gameId, Color color, Instant now);
    Optional<Instant> lastSeen(String gameId, Color color);
}
