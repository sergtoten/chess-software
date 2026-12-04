package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;

import java.time.Instant;

public record PlayerJoined(String gameId, String playerId, Color color, Instant occurredAt) implements GameEvent {
}
