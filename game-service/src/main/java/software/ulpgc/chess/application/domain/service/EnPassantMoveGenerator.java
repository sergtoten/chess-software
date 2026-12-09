package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.State;

import java.util.List;
import java.util.Optional;

public class EnPassantMoveGenerator {

    private static final List<Integer> CAPTURE_SIDES = List.of(1, -1);

    public List<Move> enPassantMoves(Board board, Color turn, State state) {
        return state.onPassant().map(target -> movesTo(board, turn, target)).orElse(List.of());
    }

    private List<Move> movesTo(Board board, Color turn, Square target) {
        Rank pawnRank = turn == Color.White ? Rank.R5 : Rank.R4;
        if (!isPawnOf(board.pieceAt(new Square(target.file(), pawnRank)), turn.oppositeColor())) return List.of();
        return CAPTURE_SIDES.stream()
                .map(side -> target.file().shift(side))
                .flatMap(Optional::stream)
                .map(file -> new Square(file, pawnRank))
                .filter(from -> isPawnOf(board.pieceAt(from), turn))
                .map(from -> new Move(from, target))
                .toList();
    }

    private boolean isPawnOf(Piece piece, Color color) {
        return piece != null && piece.isPawn() && piece.color() == color;
    }
}
