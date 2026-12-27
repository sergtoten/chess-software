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
        Seat seats,
        Position position,
        List<PlayedMove> moves,
        GameStatus status,
        Optional<GameResult> result,
        Instant createdAt,
        Instant lastActivity
) {
    public Game {
        moves = List.copyOf(moves);
    }

    public static Game start(String id, String roomCode, Player creator, Color creatorColor, Instant now) {
        return new Game(id, roomCode, Seat.of(creator, creatorColor), Position.initial(), List.of(),
                GameStatus.Waiting, Optional.empty(), now, now);
    }

    public Game join(Player guest, Instant now) {
        return new Game(id, roomCode, seats.join(guest), position, moves, GameStatus.Ongoing, result, createdAt, now);
    }

    public Game withMove(PlayedMove playedMove, Position nextPosition, GameStatus newStatus, Instant now) {
        List<PlayedMove> newMoves = new ArrayList<>(moves);
        newMoves.add(playedMove);
        Optional<GameResult> newResult = GameResult.after(newStatus, nextPosition.turn());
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
        return isInProgress() && position.drawClaimable();
    }

    public boolean isInProgress() {
        return status == GameStatus.Ongoing || status == GameStatus.Check;
    }

    public Color turn() {
        return position.turn();
    }

    public Optional<Player> white() {
        return seats.white();
    }

    public Optional<Player> black() {
        return seats.black();
    }

    public Optional<Color> colorOf(String playerId) {
        return seats.colorOf(playerId);
    }

    private Game finish(GameStatus endStatus, Color loser, Instant endedAt) {
        return with(position, moves, endStatus, GameResult.after(endStatus, loser), endedAt);
    }

    private Game with(Position newPosition, List<PlayedMove> newMoves, GameStatus newStatus,
                      Optional<GameResult> newResult, Instant newLastActivity) {
        return new Game(id, roomCode, seats, newPosition, newMoves, newStatus, newResult, createdAt, newLastActivity);
    }
}
