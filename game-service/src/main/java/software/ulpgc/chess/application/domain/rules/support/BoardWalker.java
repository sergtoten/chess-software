package software.ulpgc.chess.application.domain.rules.support;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class BoardWalker {
    public static List<Move> jumps(Board board, Square source, int[][] directions) {
        Color color = board.pieceColor(source);
        return Arrays.stream(directions)
                .map(direction -> step(source, direction))
                .flatMap(Optional::stream)
                .filter(target -> canLandOn(board, target, color))
                .map(target -> new Move(source, target))
                .toList();
    }

    public static List<Move> slides(Board board, Square source, int[][] directions) {
        Color color = board.pieceColor(source);
        return Arrays.stream(directions)
                .flatMap(direction -> movesAlong(board, source, direction, color).stream())
                .toList();
    }

    private static List<Move> movesAlong(Board board, Square source, int[] direction, Color color) {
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

    private static Optional<Square> step(Square from, int[] direction) {
        int file = from.file().ordinal() + direction[0];
        int rank = from.rank().ordinal() + direction[1];
        return Square.isInside(file, rank) ? Optional.of(Square.at(file, rank)) : Optional.empty();
    }

    private static boolean canLandOn(Board board, Square target, Color color) {
        Piece found = board.pieceAt(target);
        return found == null || found.color() != color;
    }
}
