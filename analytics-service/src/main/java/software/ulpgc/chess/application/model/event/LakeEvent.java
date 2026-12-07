package software.ulpgc.chess.application.model.event;

import java.time.Instant;

/**
 * Un evento leído del data lake. Es la copia de analytics-service de los eventos
 * que publica game-service: los servicios no comparten clases, solo el formato de la línea JSON.
 */
public sealed interface LakeEvent permits GameCreated, PlayerJoined, MoveMade, GameFinished {
    String eventId();

    String gameId();

    Instant occurredAt();
}
