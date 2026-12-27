package software.ulpgc.chess.application.usecases.input;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.board.Square;

import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class MoveReader {

    static final String MOVE = "move";
    static final String PROMOTION = "promotion";
    private static final Pattern MOVE_FORMAT = Pattern.compile("[a-h][1-8][a-h][1-8]");
    private static final Set<String> PROMOTION_KINDS = Set.of("Queen", "Rook", "Bishop", "Knight");

    public record MoveRequest(Move move, Optional<String> promotionKind) {}

    public static Optional<MoveRequest> from(UseCase.Input input) {
        String move = input.get(MOVE);
        String promotion = input.get(PROMOTION);
        if (!isValidMove(move) || !isValidPromotion(promotion)) return Optional.empty();
        return Optional.of(new MoveRequest(toMove(move), Optional.ofNullable(promotion)));
    }

    private static boolean isValidMove(String move) {
        return move != null && MOVE_FORMAT.matcher(move).matches();
    }

    private static boolean isValidPromotion(String promotion) {
        return promotion == null || PROMOTION_KINDS.contains(promotion);
    }

    private static Move toMove(String move) {
        return new Move(Square.at(move.substring(0, 2)), Square.at(move.substring(2, 4)));
    }
}
