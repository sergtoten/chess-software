package software.ulpgc.chess.application.model.event;

import java.time.Instant;

/** {@code status} es el estado de la partida tras la jugada: Ongoing, Check, Checkmate o Stalemate. */
public record MoveMade(String eventId, String gameId, Instant occurredAt, String move, String status)
        implements LakeEvent {
}
