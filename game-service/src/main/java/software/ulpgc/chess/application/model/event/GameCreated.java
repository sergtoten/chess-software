package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;

import java.time.Instant;

public record GameCreated(String gameId, String roomCode, String creatorId, Color creatorColor, Instant occurredAt)
        implements GameEvent {

    public static GameCreated of(Game game) {
        Player creator = game.white().or(game::black).orElseThrow();
        Color creatorColor = game.white().isPresent() ? Color.White : Color.Black;
        return new GameCreated(game.id(), game.roomCode(), creator.id(), creatorColor, game.createdAt());
    }
}
