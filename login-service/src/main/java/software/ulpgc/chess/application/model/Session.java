package software.ulpgc.chess.application.model;

import java.time.Duration;
import java.time.Instant;

public record Session(String token, String userId, Instant expiresAt) {
    public static final Duration DURATION = Duration.ofHours(24);

    public static Session start(String token, String userId, Instant now) {
        return new Session(token, userId, now.plus(DURATION));
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
