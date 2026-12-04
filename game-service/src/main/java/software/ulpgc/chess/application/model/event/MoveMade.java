package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;

import java.time.Instant;

/** Un movimiento aplicado; {@code status} es el estado tras moverlo (Ongoing, Check, Checkmate o Stalemate). */
public record MoveMade(String gameId, String playerId, Color color, PlayedMove move, GameStatus status, Instant occurredAt)
        implements GameEvent {
}
