package software.ulpgc.chess.application.model.game;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.position.Position;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record Game(
        String id,
        String roomCode,
        Optional<Player> white,
        Optional<Player> black,
        Position position,
        List<PlayedMove> moves,
        GameStatus status,
        Optional<GameResult> result,
        Instant createdAt,
        Instant lastActivity
) {
    private static final int HALF_MOVES_FOR_DRAW = 100;

    public Game {
        moves = List.copyOf(moves);
    }

    public static Game start(String id, String roomCode, Player creator, Color creatorColor, Instant now) {
        Optional<Player> white = seatFor(creatorColor, Color.White, creator);
        Optional<Player> black = seatFor(creatorColor, Color.Black, creator);
        return new Game(id, roomCode, white, black, Position.initial(), List.of(), GameStatus.Waiting, Optional.empty(), now, now);
    }

    public Game join(Player guest, Instant now) {
        Optional<Player> whitePlayer = fillSeat(white, guest);
        Optional<Player> blackPlayer = fillSeat(black, guest);
        return new Game(id, roomCode, whitePlayer, blackPlayer, position, moves, GameStatus.Ongoing, result, createdAt, now);
    }

    public Game withMove(PlayedMove playedMove, Position nextPosition, GameStatus newStatus, Instant now) {
        List<PlayedMove> newMoves = new ArrayList<>(moves);
        newMoves.add(playedMove);
        Optional<GameResult> newResult = resultOf(newStatus, nextPosition.turn());
        return with(nextPosition, newMoves, newStatus, newResult, now);
    }

    public Game resign(Color loser, Instant now) {
        return finish(GameStatus.Resigned, loser, now);
    }

    public Game abandon(Color loser, Instant endedAt) {
        return finish(GameStatus.Abandoned, loser, endedAt);
    }

    public Game timeOut(Color loser, Instant endedAt) {
        return finish(GameStatus.TimedOut, loser, endedAt);
    }

    public Game claimDraw(Instant endedAt) {
        return with(position, moves, GameStatus.DrawClaimed, Optional.of(GameResult.Draw), endedAt);
    }

    public boolean canClaimDraw() {
        return isInProgress() && position.halfMoveClock() >= HALF_MOVES_FOR_DRAW;
    }

    public boolean isInProgress() {
        return status == GameStatus.Ongoing || status == GameStatus.Check;
    }

    public Color turn() {
        return position.turn();
    }

    public Optional<Color> colorOf(String playerId) {
        if (sits(white, playerId)) return Optional.of(Color.White);
        if (sits(black, playerId)) return Optional.of(Color.Black);
        return Optional.empty();
    }

    private Game finish(GameStatus endStatus, Color loser, Instant endedAt) {
        return with(position, moves, endStatus, resultOf(endStatus, loser), endedAt);
    }

    private Game with(Position newPosition, List<PlayedMove> newMoves, GameStatus newStatus,
                      Optional<GameResult> newResult, Instant newLastActivity) {
        return new Game(id, roomCode, white, black, newPosition, newMoves, newStatus, newResult, createdAt, newLastActivity);
    }

    private static boolean sits(Optional<Player> seat, String playerId) {
        return seat.map(player -> player.id().equals(playerId)).orElse(false);
    }

    private static Optional<GameResult> resultOf(GameStatus status, Color loser) {
        return switch (status) {
            case Resigned, Checkmate, Abandoned, TimedOut -> Optional.of(loser == Color.White ? GameResult.BlackWins : GameResult.WhiteWins);
            case Stalemate -> Optional.of(GameResult.Draw);
            default -> Optional.empty();
        };
    }

    private static Optional<Player> seatFor(Color creatorColor, Color seatColor, Player creator) {
        return creatorColor == seatColor ? Optional.of(creator) : Optional.empty();
    }

    private static Optional<Player> fillSeat(Optional<Player> seat, Player guest) {
        return seat.isEmpty() ? Optional.of(guest) : seat;
    }
}
