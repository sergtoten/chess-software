package software.ulpgc.chess.application.domain.rules.support;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.File;
import software.ulpgc.chess.application.model.position.CastlingRight;

import java.util.List;

public record CastlingSide(CastlingRight whiteRight, CastlingRight blackRight,
                           File rookFile, File targetFile, List<File> emptyFiles) {

    private static final CastlingSide SHORT = new CastlingSide(
            CastlingRight.WhiteShort, CastlingRight.BlackShort, File.H, File.G, List.of(File.F, File.G));
    private static final CastlingSide LONG = new CastlingSide(
            CastlingRight.WhiteLong, CastlingRight.BlackLong, File.A, File.C, List.of(File.B, File.C, File.D));

    public static final List<CastlingSide> SIDES = List.of(SHORT, LONG);

    public CastlingRight rightOf(Color color) {
        return color == Color.White ? whiteRight : blackRight;
    }
}