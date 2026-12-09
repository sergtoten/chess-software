package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.File;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.State;

import java.util.List;
import java.util.stream.Stream;

public class GameRules {

    private final MoveGenerate moveGenerate;
    private final CastlingMoveGenerator castlingMoveGenerator;
    private final EnPassantMoveGenerator enPassantMoveGenerator;

    public GameRules(MoveGenerate moveGenerate, CastlingMoveGenerator castlingMoveGenerator,
                     EnPassantMoveGenerator enPassantMoveGenerator) {
        this.moveGenerate = moveGenerate;
        this.castlingMoveGenerator = castlingMoveGenerator;
        this.enPassantMoveGenerator = enPassantMoveGenerator;
    }

    public GameStatus statusOf(Board board, Color turn, State state) {
        boolean hasMoves = !legalMoves(board, turn, state).isEmpty();
        boolean inCheck = !isKingSafe(board, turn);
        if (!hasMoves) return inCheck ? GameStatus.Checkmate : GameStatus.Stalemate;
        return inCheck ? GameStatus.Check : GameStatus.Ongoing;
    }

    public List<Move> legalMoves(Board board, Color turn, State state) {
        return Stream.of(
                        moveGenerate.movesOf(board, turn),
                        castlingLegalMoves(board, turn, state),
                        enPassantMoveGenerator.enPassantMoves(board, turn, state))
                .flatMap(List::stream)
                .filter(move -> isKingSafe(board.move(move.from(), move.to()), turn))
                .toList();
    }

    private List<Move> castlingLegalMoves(Board board, Color turn, State state) {
        return castlingMoveGenerator.castlingMoves(board, turn, state)
                .stream()
                .filter(move -> isCastlingLegal(board, turn, move))
                .toList();
    }

    private boolean isCastlingLegal(Board board, Color turn, Move move) {
        return isKingSafe(board, turn) && isPassingSquareSafe(board, turn, move);
    }

    private boolean isPassingSquareSafe(Board board, Color turn, Move move) {
        return isKingSafe(board.move(move.from(), passingSquare(move)), turn);
    }

    private Square passingSquare(Move move) {
        File passing = move.to().file() == File.G ? File.F : File.D;
        return new Square(passing, move.from().rank());
    }

    private boolean isKingSafe(Board board, Color color) {
        return moveGenerate.movesOf(board, color.oppositeColor()).stream()
                .map(move -> board.pieceAt(move.to()))
                .noneMatch(piece -> piece != null && piece.isKing());
    }
}
