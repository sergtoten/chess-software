package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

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
        return Arrays.stream(directions)
                .map(direction -> step(source, direction))
                .flatMap(Optional::stream)
                .filter(target -> canLandOn(board, target, color))
                .map(target -> new Move(source, target))
                .toList();
    }

    private List<Move> slides(Board board, Square source, int[][] directions) {
        Color color = board.pieceAt(source).color();
        return Arrays.stream(directions)
                .flatMap(direction -> movesAlong(board, source, direction, color).stream())
                .toList();
    }

    private List<Move> movesAlong(Board board, Square source, int[] direction, Color color) {
        List<Move> moves = new ArrayList<>();
        Optional<Square> next = step(source, direction);
        while (next.isPresent()) {
            Square target = next.get();
            if (canLandOn(board, target, color)) moves.add(new Move(source, target));
            if (board.pieceAt(target) != null) break;
            next = step(target, direction);
        }
        return moves;
    }

    private Optional<Square> step(Square from, int[] direction) {
        int file = from.file().ordinal() + direction[0];
        int rank = from.rank().ordinal() + direction[1];
        return Square.isInside(file, rank) ? Optional.of(Square.at(file, rank)) : Optional.empty();
    }

    private boolean canLandOn(Board board, Square target, Color color) {
        Piece found = board.pieceAt(target);
        return found == null || found.color() != color;
    }
}
