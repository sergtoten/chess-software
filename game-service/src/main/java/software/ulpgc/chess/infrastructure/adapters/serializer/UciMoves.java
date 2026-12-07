package software.ulpgc.chess.infrastructure.adapters.serializer;

import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.position.Move;

import java.util.Map;

public class UciMoves {
    private static final Map<Piece, String> PROMOTION_LETTERS = Map.of(
            Piece.WhiteQueen, "q",  Piece.BlackQueen, "q",
            Piece.WhiteRook, "r",   Piece.BlackRook, "r",
            Piece.WhiteBishop, "b", Piece.BlackBishop, "b",
            Piece.WhiteKnight, "n", Piece.BlackKnight, "n");


    public static String toText(PlayedMove played) {
        Move move = played.move();
        return square(move.from()) + square(move.to()) + played.promotion().map(UciMoves::promotionLetter).orElse("");
    }
    private static String promotionLetter(Piece piece) {
        return PROMOTION_LETTERS.get(piece);
    }

    private static String square(Square square) {
        return "" + square.file().symbol() + square.rank().symbol();
    }


}
