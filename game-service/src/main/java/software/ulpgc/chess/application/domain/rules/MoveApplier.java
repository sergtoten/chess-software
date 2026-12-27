package software.ulpgc.chess.application.domain.rules;

import software.ulpgc.chess.application.domain.rules.exception.IllegalMove;
import software.ulpgc.chess.application.domain.rules.exception.InvalidPromotion;
import software.ulpgc.chess.application.domain.rules.exception.UnexpectedPromotion;
import software.ulpgc.chess.application.domain.rules.support.StateUpdater;
import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.model.position.State;

import java.util.Optional;

public class MoveApplier {

    private final GameRules gameRules;

    public MoveApplier(GameRules gameRules) {
        this.gameRules = gameRules;
    }

    public Position applyMove(Position position, Move move, Optional<Piece> promotion) {
        if (!isLegal(position, move)) throw new IllegalMove();
        return nextPosition(position, move, promotion);
    }

    private Board applyPromotion(Board movedBoard, Move move, Piece moved, Optional<Piece> promotion) {
        if (isPromotion(moved, move.to()))
            return movedBoard.promote(move.to(), validPromotion(promotion, moved.color()));
        if (promotion.isPresent()) throw new UnexpectedPromotion();
        return movedBoard;
    }

    private Piece validPromotion(Optional<Piece> promotion, Color color) {
        return promotion
                .filter(chosen -> isValidPromotion(chosen, color))
                .orElseThrow(InvalidPromotion::new);
    }

    private boolean isPromotion(Piece piece, Square to) {
        Rank lastRank = piece.color() == Color.White ? Rank.R8 : Rank.R1;
        return piece.isPawn() && to.rank() == lastRank;
    }

    private boolean isValidPromotion(Piece piece, Color color) {
        return piece.color() == color && !piece.isPawn() && !piece.isKing();
    }

    private boolean isLegal(Position position, Move move) {
        return gameRules.legalMoves(position.board(), position.turn(), position.state()).contains(move);
    }
    private Position nextPosition(Position position, Move move, Optional<Piece> promotion) {
        Board board = position.board();
        Piece moved = board.pieceAt(move.from());
        Piece captured = board.pieceAt(move.to());
        State nextState = StateUpdater.nextState(position.state(), move, moved, captured);
        Board nextBoard = applyPromotion(board.move(move.from(), move.to()), move, moved, promotion);
        return new Position(nextBoard, nextState);
    }
}
