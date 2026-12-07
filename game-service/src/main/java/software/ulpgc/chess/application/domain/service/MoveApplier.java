package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.domain.IllegalMoveException;
import software.ulpgc.chess.application.model.board.*;
import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.model.position.State;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public class MoveApplier {

    private static final Square A1 = Square.at("a1");
    private static final Square H1 = Square.at("h1");
    private static final Square A8 = Square.at("a8");
    private static final Square H8 = Square.at("h8");

    private final GameRules gameRules;

    public MoveApplier(GameRules gameRules) {
        this.gameRules = gameRules;
    }

    public Position applyMove(Position position, Move move) {
        return applyMove(position, move, Optional.empty());
    }

    public Position applyMove(Position position, Move move, Optional<Piece> promotion) {
        Board board = position.board();
        Color turn = position.turn();
        if (!gameRules.legalMoves(board, turn, position.state()).contains(move)) {
            throw new IllegalMoveException("Movimiento ilegal");
        }
        Piece moved = board.pieceAt(move.from());
        Piece captured = board.pieceAt(move.to());
        State nextState = nextState(position.state(), move, moved, captured);
        Board nextBoard = applyPromotion(board.move(move.from(), move.to()), move, moved, promotion);
        return new Position(nextBoard, nextState);
    }

    private Board applyPromotion(Board movedBoard, Move move, Piece moved, Optional<Piece> promotion) {
        if (!isPromotion(moved, move.to())) {
            if (promotion.isPresent()) throw new IllegalMoveException("Promoción en un movimiento que no promociona");
            return movedBoard;
        }
        Piece piece = promotion
                .filter(chosen -> isValidPromotion(chosen, moved.color()))
                .orElseThrow(() -> new IllegalMoveException("Promoción inválida"));
        return movedBoard.promote(move.to(), piece);
    }

    private boolean isPromotion(Piece piece, Square to) {
        Rank lastRank = piece.isWhite() ? Rank.R8 : Rank.R1;
        return piece.isPawn() && to.rank() == lastRank;
    }

    private boolean isValidPromotion(Piece piece, Color turn) {
        return piece.color() == turn && !piece.isPawn() && !piece.isKing();
    }

    private State nextState(State current, Move move, Piece moved, Piece captured) {
        Color turn = current.turn();
        int fullMoveNumber = turn == Color.Black ? current.fullMoveNumber() + 1 : current.fullMoveNumber();
        int halfMoveClock = moved.isPawn() || captured != null ? 0 : current.halfMoveClock() + 1;
        Set<CastlingRight> castlings = castlingsAfter(current.castlings(), move, moved);
        return new State(turn.oppositeColor(), castlings, enPassantAfter(move, moved), halfMoveClock, fullMoveNumber);
    }

    /** Si un peón avanza dos casillas, la que salta queda disponible para comer al paso en la jugada siguiente. */
    private Optional<Square> enPassantAfter(Move move, Piece moved) {
        int fromRank = move.from().rank().ordinal();
        int toRank = move.to().rank().ordinal();
        if (!moved.isPawn() || Math.abs(toRank - fromRank) != 2) return Optional.empty();
        return Optional.of(Square.at(move.from().file().ordinal(), (fromRank + toRank) / 2));
    }

    private Set<CastlingRight> castlingsAfter(Set<CastlingRight> current, Move move, Piece moved) {
        Set<CastlingRight> castlings = EnumSet.noneOf(CastlingRight.class);
        castlings.addAll(current);
        if (moved.isKing()) removeKingCastlings(castlings, moved.color());
        removeIfCorner(castlings, move.from());
        removeIfCorner(castlings, move.to());
        return castlings;
    }

    private void removeKingCastlings(Set<CastlingRight> castlings, Color color) {
        if (color == Color.White) {
            castlings.remove(CastlingRight.WhiteShort);
            castlings.remove(CastlingRight.WhiteLong);
        } else {
            castlings.remove(CastlingRight.BlackShort);
            castlings.remove(CastlingRight.BlackLong);
        }
    }

    private void removeIfCorner(Set<CastlingRight> castlings, Square square) {
        if (square.equals(A1)) castlings.remove(CastlingRight.WhiteLong);
        if (square.equals(H1)) castlings.remove(CastlingRight.WhiteShort);
        if (square.equals(A8)) castlings.remove(CastlingRight.BlackLong);
        if (square.equals(H8)) castlings.remove(CastlingRight.BlackShort);
    }
}
