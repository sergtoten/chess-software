package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.domain.IllegalMoveException;
import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.model.position.State;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MoveApplier {

    private static final Map<Square, CastlingRight> CORNER_RIGHTS = Map.of(
            Square.at("a1"), CastlingRight.WhiteLong, Square.at("h1"), CastlingRight.WhiteShort,
            Square.at("a8"), CastlingRight.BlackLong, Square.at("h8"), CastlingRight.BlackShort);

    private static final Map<Color, Set<CastlingRight>> KING_RIGHTS = Map.of(
            Color.White, Set.of(CastlingRight.WhiteShort, CastlingRight.WhiteLong),
            Color.Black, Set.of(CastlingRight.BlackShort, CastlingRight.BlackLong));

    private final GameRules gameRules;

    public MoveApplier(GameRules gameRules) {
        this.gameRules = gameRules;
    }

    public Position applyMove(Position position, Move move) {
        return applyMove(position, move, Optional.empty());
    }

    public Position applyMove(Position position, Move move, Optional<Piece> promotion) {
        Board board = position.board();
        if (!gameRules.legalMoves(board, position.turn(), position.state()).contains(move)) throw new IllegalMoveException("Illegal move");
        Piece moved = board.pieceAt(move.from());
        Piece captured = board.pieceAt(move.to());
        State nextState = nextState(position.state(), move, moved, captured);
        Board nextBoard = applyPromotion(board.move(move.from(), move.to()), move, moved, promotion);
        return new Position(nextBoard, nextState);
    }

    private Board applyPromotion(Board movedBoard, Move move, Piece moved, Optional<Piece> promotion) {
        if (!isPromotion(moved, move.to())) {
            if (promotion.isPresent()) throw new IllegalMoveException("Promotion within a movement that does not promote");
            return movedBoard;
        }
        Piece piece = promotion
                .filter(chosen -> isValidPromotion(chosen, moved.color()))
                .orElseThrow(() -> new IllegalMoveException("Invalid promotion"));
        return movedBoard.promote(move.to(), piece);
    }

    private State nextState(State current, Move move, Piece moved, Piece captured) {
        Color turn = current.turn();
        int fullMoveNumber = turn == Color.Black ? current.fullMoveNumber() + 1 : current.fullMoveNumber();
        int halfMoveClock = moved.isPawn() || captured != null ? 0 : current.halfMoveClock() + 1;
        Set<CastlingRight> castlings = castlingsAfter(current.castlings(), move, moved);
        return new State(turn.oppositeColor(), castlings, enPassantAfter(move, moved), halfMoveClock, fullMoveNumber);
    }

    private Optional<Square> enPassantAfter(Move move, Piece moved) {
        if (!isDoubleStep(move, moved)) return Optional.empty();
        Rank skipped = moved.color() == Color.White ? Rank.R3 : Rank.R6;
        return Optional.of(new Square(move.from().file(), skipped));
    }

    private boolean isDoubleStep(Move move, Piece moved) {
        Rank start = moved.color() == Color.White ? Rank.R2 : Rank.R7;
        Rank jump = moved.color() == Color.White ? Rank.R4 : Rank.R5;
        return moved.isPawn() && move.from().rank() == start && move.to().rank() == jump;
    }

    private Set<CastlingRight> castlingsAfter(Set<CastlingRight> current, Move move, Piece moved) {
        Set<CastlingRight> castlings = EnumSet.noneOf(CastlingRight.class);
        castlings.addAll(current);
        if (moved.isKing()) castlings.removeAll(KING_RIGHTS.get(moved.color()));
        castlings.remove(CORNER_RIGHTS.get(move.from()));
        castlings.remove(CORNER_RIGHTS.get(move.to()));
        return castlings;
    }

    private boolean isPromotion(Piece piece, Square to) {
        Rank lastRank = piece.color() == Color.White ? Rank.R8 : Rank.R1;
        return piece.isPawn() && to.rank() == lastRank;
    }

    private boolean isValidPromotion(Piece piece, Color color) {
        return piece.color() == color && !piece.isPawn() && !piece.isKing();
    }
}
