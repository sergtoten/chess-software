package software.ulpgc.chess.application.domain.rules.support;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.State;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class StateUpdater {

    private static final Map<Square, CastlingRight> CORNER_RIGHTS = Map.of(
            Square.at("a1"), CastlingRight.WhiteLong, Square.at("h1"), CastlingRight.WhiteShort,
            Square.at("a8"), CastlingRight.BlackLong, Square.at("h8"), CastlingRight.BlackShort);

    private static final Map<Color, Set<CastlingRight>> KING_RIGHTS = Map.of(
            Color.White, Set.of(CastlingRight.WhiteShort, CastlingRight.WhiteLong),
            Color.Black, Set.of(CastlingRight.BlackShort, CastlingRight.BlackLong));

    public static State nextState(State current, Move move, Piece moved, Piece captured) {
        Color turn = current.turn();
        Set<CastlingRight> castlings = castlingsAfter(current.castlings(), move, moved);
        int halfMoveClock = moved.isPawn() || captured != null ? 0 : current.halfMoveClock() + 1;
        int fullMoveNumber = turn == Color.Black ? current.fullMoveNumber() + 1 : current.fullMoveNumber();
        return new State(turn.oppositeColor(), castlings, enPassantAfter(move, moved), halfMoveClock, fullMoveNumber);
    }

    private static Optional<Square> enPassantAfter(Move move, Piece moved) {
        if (!isDoubleStep(move, moved)) return Optional.empty();
        Rank skipped = moved.color() == Color.White ? Rank.R3 : Rank.R6;
        return Optional.of(new Square(move.fromFile(), skipped));
    }

    private static boolean isDoubleStep(Move move, Piece moved) {
        Rank start = moved.color() == Color.White ? Rank.R2 : Rank.R7;
        Rank jump = moved.color() == Color.White ? Rank.R4 : Rank.R5;
        return moved.isPawn() && move.fromRank() == start && move.toRank() == jump;
    }

    private static Set<CastlingRight> castlingsAfter(Set<CastlingRight> current, Move move, Piece moved) {
        Set<CastlingRight> castlings = EnumSet.noneOf(CastlingRight.class);
        castlings.addAll(current);
        return removeCastling(castlings, move, moved);
    }

    private static Set<CastlingRight> removeCastling(Set<CastlingRight> castlings, Move move, Piece moved) {
        if (moved.isKing()) castlings.removeAll(KING_RIGHTS.get(moved.color()));
        castlings.remove(CORNER_RIGHTS.get(move.from()));
        castlings.remove(CORNER_RIGHTS.get(move.to()));
        return castlings;
    }
}
