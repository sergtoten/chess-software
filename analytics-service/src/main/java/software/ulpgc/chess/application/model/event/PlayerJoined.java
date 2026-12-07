package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.Color;

import java.time.Instant;

public record PlayerJoined(String eventId, String gameId, Instant occurredAt, String playerId, Color color)
        implements LakeEvent {
}
