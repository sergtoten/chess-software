package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;

import java.time.Instant;

public record GameCreated(String gameId, String roomCode, String creatorId, Color creatorColor, Instant occurredAt)
        implements GameEvent {
}
