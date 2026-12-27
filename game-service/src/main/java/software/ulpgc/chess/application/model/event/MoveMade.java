package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.game.Player;

import java.time.Instant;

public record MoveMade(String gameId, String playerId, Color color, PlayedMove move, GameStatus status, Instant occurredAt)
        implements GameEvent {

    public static MoveMade of(Game game, Color color) {
        Player player = (color == Color.White ? game.white() : game.black()).orElseThrow();
        return new MoveMade(game.id(), player.id(), color, game.moves().getLast(), game.status(), game.lastActivity());
    }
}
