package software.ulpgc.chess.infrastructure.adapters;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.position.CastlingRight;

import java.util.Map;
import java.util.stream.Collectors;

public class FenSymbols {

    public static final Map<Piece, Character> PIECE_SYMBOLS = Map.ofEntries(
            Map.entry(Piece.WhitePawn, 'P'),   Map.entry(Piece.BlackPawn, 'p'),
            Map.entry(Piece.WhiteKnight, 'N'), Map.entry(Piece.BlackKnight, 'n'),
            Map.entry(Piece.WhiteBishop, 'B'), Map.entry(Piece.BlackBishop, 'b'),
            Map.entry(Piece.WhiteRook, 'R'),   Map.entry(Piece.BlackRook, 'r'),
            Map.entry(Piece.WhiteQueen, 'Q'),  Map.entry(Piece.BlackQueen, 'q'),
            Map.entry(Piece.WhiteKing, 'K'),   Map.entry(Piece.BlackKing, 'k')
    );

    public static final Map<Color, Character> TURN_SYMBOLS = Map.ofEntries(
            Map.entry(Color.White, 'w'), Map.entry(Color.Black, 'b')
    );

    public static final Map<CastlingRight, Character> CASTLING_SYMBOLS = Map.ofEntries(
            Map.entry(CastlingRight.WhiteShort, 'K'), Map.entry(CastlingRight.BlackShort, 'k'),
            Map.entry(CastlingRight.WhiteLong, 'Q'),  Map.entry(CastlingRight.BlackLong, 'q')
    );

    public static final Map<Character, Piece> PIECE_BY_SYMBOL = inverse(PIECE_SYMBOLS);
    public static final Map<Character, Color> TURN_BY_SYMBOL = inverse(TURN_SYMBOLS);
    public static final Map<Character, CastlingRight> CASTLING_BY_SYMBOL = inverse(CASTLING_SYMBOLS);

    private static <K, V> Map<V, K> inverse(Map<K, V> map) {
        return map.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getValue, Map.Entry::getKey));
    }
}
