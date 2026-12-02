package software.ulpgc.chess.application.domain.service;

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
        Piece piece = board.pieceAt(source);
        List<Move> moves = new ArrayList<>();
        if (piece.isBishop() || piece.isQueen()) moves.addAll(slides(board, source, BISHOP));
        if (piece.isRook() || piece.isQueen()) moves.addAll(slides(board, source, ROOK));
        if (piece.isKnight()) moves.addAll(jumps(board, source, KNIGHT));
        if (piece.isKing()) moves.addAll(jumps(board, source, KING));
        if (piece.isPawn()) moves.addAll(pawnMoveGenerate.pawnMoves(board, source, piece));
        return moves;
    }

    private List<Move> jumps(Board board, Square source, int[][] directions) {
        Color color = board.pieceAt(source).color();
        List<Move> moves = new ArrayList<>();
        for (int[] direction : directions) {
            int file = source.file().ordinal() + direction[0];
            int rank = source.rank().ordinal() + direction[1];
            if (!Square.isInside(file, rank)) continue;
            Square target = Square.at(file, rank);
            Piece found = board.pieceAt(target);
            if (found == null || found.color() != color) moves.add(new Move(source, target));
        }
        return moves;
    }

    private List<Move> slides(Board board, Square source, int[][] directions) {
        Color color = board.pieceAt(source).color();
        List<Move> moves = new ArrayList<>();
        for (int[] direction : directions) {
            int file = source.file().ordinal() + direction[0];
            int rank = source.rank().ordinal() + direction[1];
            while (Square.isInside(file, rank)) {
                Square target = Square.at(file, rank);
                Piece found = board.pieceAt(target);
                if (found != null) {
                    if (found.color() != color) moves.add(new Move(source, target));
                    break;
                }
                moves.add(new Move(source, target));
                file += direction[0];
                rank += direction[1];
            }
        }
        return moves;
    }
}
