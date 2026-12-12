package software.ulpgc.chess.application.model.event;

import java.time.Instant;

public sealed interface LakeEvent permits GameCreated, PlayerJoined, MoveMade, GameFinished {
    String eventId();

    String gameId();

    Instant occurredAt();
}
