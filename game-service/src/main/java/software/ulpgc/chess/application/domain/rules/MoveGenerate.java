package software.ulpgc.chess.application.domain.rules;

import software.ulpgc.chess.application.domain.rules.support.BoardWalker;
import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;

import java.util.ArrayList;
import java.util.List;

public class MoveGenerate {

    private static final int[][] BISHOP = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] ROOK = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] KNIGHT = {
            {1, 2}, {1, -2}, {-1, 2}, {-1, -2},
            {2, 1}, {2, -1}, {-2, 1}, {-2, -1}
    };
    private static final int[][] KING = {
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1},
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    private final PawnMoveGenerate pawnMoveGenerate;

    public MoveGenerate(PawnMoveGenerate pawnMoveGenerate) {
        this.pawnMoveGenerate = pawnMoveGenerate;
    }

    public List<Move> movesOf(Board board, Color color) {
        return board.pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == color)
                .flatMap(entry -> movesFrom(board, entry.getKey()).stream())
                .toList();
    }

    private List<Move> movesFrom(Board board, Square source) {
        List<Move> moves = new ArrayList<>();
        Piece piece = board.pieceAt(source);
        if (piece.isBishop() || piece.isQueen()) moves.addAll(BoardWalker.slides(board, source, BISHOP));
        if (piece.isRook() || piece.isQueen()) moves.addAll(BoardWalker.slides(board, source, ROOK));
        if (piece.isKnight()) moves.addAll(BoardWalker.jumps(board, source, KNIGHT));
        if (piece.isKing()) moves.addAll(BoardWalker.jumps(board, source, KING));
        if (piece.isPawn()) moves.addAll(pawnMoveGenerate.pawnMoves(board, source, piece));
        return moves;
    }

}
