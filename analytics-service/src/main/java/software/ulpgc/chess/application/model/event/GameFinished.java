package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.GameResult;

import java.time.Instant;

public record GameFinished(String eventId, String gameId, Instant occurredAt, GameResult result, String reason)
        implements LakeEvent {
}
