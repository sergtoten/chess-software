package software.ulpgc.chess.application.model.event;

import java.time.Instant;


public sealed interface GameEvent permits GameCreated, PlayerJoined, MoveMade, GameFinished {
    String gameId();

    Instant occurredAt();
}
