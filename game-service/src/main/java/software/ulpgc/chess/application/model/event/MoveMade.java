package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;

import java.time.Instant;

public record MoveMade(String gameId, String playerId, Color color, PlayedMove move, GameStatus status, Instant occurredAt)
        implements GameEvent {

    public static MoveMade of(Game game, String playerId, Color color) {
        return new MoveMade(game.id(), playerId, color, game.moves().getLast(), game.status(), game.lastActivity());
    }
}
