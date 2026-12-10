package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.GameResult;

import java.time.Instant;

/** {@code reason}: Checkmate, Stalemate, Resigned, Abandoned, TimedOut o DrawClaimed. */
public record GameFinished(String eventId, String gameId, Instant occurredAt, GameResult result, String reason)
        implements LakeEvent {
}
