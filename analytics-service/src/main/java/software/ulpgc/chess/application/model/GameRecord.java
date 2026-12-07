package software.ulpgc.chess.application.model;

import java.time.Instant;
import java.util.Optional;

/** Una fila del mart games_history: el resumen de una partida construido a partir de sus eventos. */
public record GameRecord(
        String gameId,
        Optional<String> whiteId,
        Optional<String> blackId,
        String status,
        int movesCount,
        Optional<GameResult> result,
        Optional<String> reason,
        Instant createdAt,
        Optional<Instant> finishedAt
) {

    public static GameRecord created(String gameId, String creatorId, Color creatorColor, Instant at) {
        Optional<String> creator = Optional.of(creatorId);
        return new GameRecord(gameId,
                creatorColor == Color.White ? creator : Optional.empty(),
                creatorColor == Color.Black ? creator : Optional.empty(),
                "Waiting", 0, Optional.empty(), Optional.empty(), at, Optional.empty());
    }

    public GameRecord withPlayer(String playerId, Color color) {
        Optional<String> player = Optional.of(playerId);
        return new GameRecord(gameId,
                color == Color.White ? player : whiteId,
                color == Color.Black ? player : blackId,
                "Ongoing", movesCount, result, reason, createdAt, finishedAt);
    }

    public GameRecord withMove(String newStatus) {
        return new GameRecord(gameId, whiteId, blackId, newStatus, movesCount + 1, result, reason, createdAt, finishedAt);
    }

    public GameRecord finished(GameResult gameResult, String finishReason, Instant at) {
        return new GameRecord(gameId, whiteId, blackId, finishReason, movesCount,
                Optional.of(gameResult), Optional.of(finishReason), createdAt, Optional.of(at));
    }

    public Optional<Color> colorOf(String playerId) {
        if (whiteId.filter(playerId::equals).isPresent()) return Optional.of(Color.White);
        if (blackId.filter(playerId::equals).isPresent()) return Optional.of(Color.Black);
        return Optional.empty();
    }

    public Optional<String> opponentOf(String playerId) {
        return colorOf(playerId).flatMap(color -> color == Color.White ? blackId : whiteId);
    }
}
