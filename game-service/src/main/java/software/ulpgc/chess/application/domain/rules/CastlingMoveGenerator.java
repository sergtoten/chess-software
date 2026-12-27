package software.ulpgc.chess.application.domain.rules;

import software.ulpgc.chess.application.domain.rules.support.CastlingSide;
import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.File;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.State;

import java.util.List;
import java.util.Set;

public class CastlingMoveGenerator {

    public List<Move> castlingMoves(Board board, Color turn, State state) {
        Rank rank = turn == Color.White ? Rank.R1 : Rank.R8;
        Square kingSquare = new Square(File.E, rank);
        return !isKingOf(board.pieceAt(kingSquare), turn) ?
                List.of() : availableMoves(board, turn, state, kingSquare);
    }

    private List<Move> availableMoves(Board board, Color turn, State state, Square kingSquare) {
        return CastlingSide.SIDES.stream()
                .filter(side -> canCastle(board, turn, kingSquare.rank(), state.castlings(), side))
                .map(side -> new Move(kingSquare, new Square(side.targetFile(), kingSquare.rank())))
                .toList();
    }

    private boolean canCastle(Board board, Color turn, Rank rank, Set<CastlingRight> castlings, CastlingSide side) {
        if (!castlings.contains(side.rightOf(turn))) return false;
        if (!isRookOf(board.pieceAt(new Square(side.rookFile(), rank)), turn)) return false;
        return side.emptyFiles().stream().allMatch(file -> board.pieceAt(new Square(file, rank)) == null);
    }

    private boolean isKingOf(Piece piece, Color color) {
        return piece != null && piece.isKing() && piece.color() == color;
    }

    private boolean isRookOf(Piece piece, Color color) {
        return piece != null && piece.isRook() && piece.color() == color;
    }
}