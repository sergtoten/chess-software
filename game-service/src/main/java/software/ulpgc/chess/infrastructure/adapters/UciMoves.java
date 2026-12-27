package software.ulpgc.chess.infrastructure.adapters;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.position.Move;

import java.util.Map;
import java.util.Optional;

public class UciMoves {
    private static final Map<Piece, String> PROMOTION_LETTERS = Map.of(
            Piece.WhiteQueen, "q",  Piece.BlackQueen, "q",
            Piece.WhiteRook, "r",   Piece.BlackRook, "r",
            Piece.WhiteBishop, "b", Piece.BlackBishop, "b",
            Piece.WhiteKnight, "n", Piece.BlackKnight, "n");

    private static final Map<Character, String> PROMOTION_KINDS = Map.of(
            'q', "Queen",
            'r', "Rook",
            'b', "Bishop",
            'n', "Knight");



    public static String toText(PlayedMove played) {
        Move move = played.move();
        return move.from().name() + move.to().name() + played.promotion().map(UciMoves::promotionLetter).orElse("");
    }
    private static String promotionLetter(Piece piece) {
        return PROMOTION_LETTERS.get(piece);
    }

    public static PlayedMove fromText(String text) {
        return new PlayedMove(move(text), promotion(text));
    }

    private static Move move(String move) {
        return new Move(Square.at(move.substring(0, 2)), Square.at(move.substring(2, 4)));
    }

    private static Optional<Piece> promotion(String move) {
        if (move.length() == 4) return Optional.empty();
        Square to = Square.at(move.substring(2, 4));
        Color color = to.rank() == Rank.R8 ? Color.White : Color.Black;
        return Optional.of(Piece.valueOf(color.name() + PROMOTION_KINDS.get(move.charAt(4))));
    }
}
