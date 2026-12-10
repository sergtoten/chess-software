package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;

import java.time.Instant;

public record PlayerJoined(String gameId, String playerId, Color color, Instant occurredAt) implements GameEvent {

    public static PlayerJoined of(Game game, Player guest) {
        Color color = game.colorOf(guest.id()).orElseThrow();
        return new PlayerJoined(game.id(), guest.id(), color, game.lastActivity());
    }
}
