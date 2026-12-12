package software.ulpgc.chess.application.model.position;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;

public record Position(Board board, State state) {

    private static final int HALF_MOVES_FOR_DRAW = 100;

    public static Position initial() {
        return new Position(Board.initial(), State.initial());
    }

    public Color turn() {
        return state.turn();
    }

    public int halfMoveClock() {
        return state.halfMoveClock();
    }

    public boolean drawClaimable() {
        return halfMoveClock() >= HALF_MOVES_FOR_DRAW;
    }

}
