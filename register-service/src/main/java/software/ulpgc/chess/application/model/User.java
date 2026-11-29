package software.ulpgc.chess.application.model;

import java.time.Instant;

public record User(String id, String username, Instant createdAt) {
}
