package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.State;

import java.util.ArrayList;
import java.util.List;

/**
 * Captura al paso. Va aparte, como el enroque, porque depende del State (la casilla que saltó
 * el peón rival en la jugada anterior) y no solo del tablero.
 * La seguridad del rey la comprueba GameRules; quitar el peón capturado lo hace Board.move.
 */
public class EnPassantMoveGenerator {

    private static final int[] CAPTURE_SIDES = {1, -1};

    public List<Move> enPassantMoves(Board board, Color turn, State state) {
        return state.onPassant().map(target -> movesTo(board, turn, target)).orElse(List.of());
    }

    /** Peones propios a izquierda o derecha del peón rival que avanzó dos casillas. */
    private List<Move> movesTo(Board board, Color turn, Square target) {
        int file = target.file().ordinal();
        int pawnRank = target.rank().ordinal() + (turn == Color.White ? -1 : 1);
        if (!isPawnOf(board.pieceAt(Square.at(file, pawnRank)), turn.oppositeColor())) return List.of();
        List<Move> moves = new ArrayList<>();
        for (int side : CAPTURE_SIDES) {
            if (!Square.isInside(file + side, pawnRank)) continue;
            Square from = Square.at(file + side, pawnRank);
            if (isPawnOf(board.pieceAt(from), turn)) moves.add(new Move(from, target));
        }
        return moves;
    }

    private boolean isPawnOf(Piece piece, Color color) {
        return piece != null && piece.isPawn() && piece.color() == color;
    }
}
