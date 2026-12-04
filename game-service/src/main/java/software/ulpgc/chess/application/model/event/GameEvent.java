package software.ulpgc.chess.application.model.event;

import java.time.Instant;

/**
 * Hecho relevante que ya ha ocurrido en una partida (se publica después de guardarla).
 * Sellado: estos cuatro son todos los cambios que hay que escuchar.
 */
public sealed interface GameEvent permits GameCreated, PlayerJoined, MoveMade, GameFinished {
    String gameId();

    Instant occurredAt();
}
