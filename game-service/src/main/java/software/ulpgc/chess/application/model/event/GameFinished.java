package software.ulpgc.chess.application.model.event;

import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;

import java.time.Instant;

/** La partida ha terminado; {@code reason} dice cómo (Checkmate, Stalemate, Resigned o Abandoned). */
public record GameFinished(String gameId, GameStatus reason, GameResult result, Instant occurredAt) implements GameEvent {

    /** Para una partida ya terminada (tiene resultado). */
    public static GameFinished of(Game game) {
        return new GameFinished(game.id(), game.status(), game.result().orElseThrow(), game.lastActivity());
    }
}
