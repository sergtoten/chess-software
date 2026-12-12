package software.ulpgc.chess.application.model.game;

import software.ulpgc.chess.application.model.board.Color;

import java.util.Optional;

public enum GameResult {

    WhiteWins, BlackWins, Draw;

    static Optional<GameResult> after(GameStatus status, Color loser) {
        return switch (status) {
            case Resigned, Checkmate, Abandoned, TimedOut -> Optional.of(loser == Color.White ? BlackWins : WhiteWins);
            case Stalemate -> Optional.of(Draw);
            default -> Optional.empty();
        };
    }
}
