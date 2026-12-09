package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class PawnMoveGenerate {

    private static final List<Integer> CAPTURE_SIDES = List.of(1, -1);

    public List<Move> pawnMoves(Board board, Square source, Piece pawn) {
        int direction = pawn.color() == Color.White ? 1 : -1;
        Rank startRank = pawn.color() == Color.White ? Rank.R2 : Rank.R7;
        return Stream.concat(
                        advances(board, source, direction, startRank).stream(),
                        captures(board, source, pawn.color(), direction).stream())
                .toList();
    }

    private List<Move> advances(Board board, Square source, int direction, Rank startRank) {
        List<Move> moves = new ArrayList<>();
        int file = source.file().ordinal();
        int maxSteps = source.rank() == startRank ? 2 : 1;
        for (int step = 1; step <= maxSteps; step++) {
            int rank = source.rank().ordinal() + step * direction;
            if (!Square.isInside(file, rank)) break;
            Square target = Square.at(file, rank);
            if (board.pieceAt(target) != null) break;
            moves.add(new Move(source, target));
        }
        return moves;
    }

    private List<Move> captures(Board board, Square source, Color color, int direction) {
        return CAPTURE_SIDES.stream()
                .map(side -> diagonal(source, side, direction))
                .flatMap(Optional::stream)
                .filter(target -> isEnemyOf(board.pieceAt(target), color))
                .map(target -> new Move(source, target))
                .toList();
    }

    private Optional<Square> diagonal(Square source, int side, int direction) {
        return source.file().shift(side)
                .flatMap(file -> source.rank().shift(direction).map(rank -> new Square(file, rank)));
    }

    private boolean isEnemyOf(Piece piece, Color color) {
        return piece != null && piece.color() != color;
    }
}
