package software.ulpgc.chess.application.model.event;

import java.time.Instant;

public record MoveMade(String eventId, String gameId, Instant occurredAt, String move, String status)
        implements LakeEvent {
}
