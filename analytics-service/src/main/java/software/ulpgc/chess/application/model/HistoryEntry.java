package software.ulpgc.chess.application.model;

import java.time.Instant;
import java.util.Optional;

/** Una partida vista por uno de sus jugadores: lo que se le enseña en "Mis partidas". */
public record HistoryEntry(
        String gameId,
        Color color,
        Optional<String> opponentName,
        String status,
        int movesCount,
        Optional<Outcome> outcome,
        Instant createdAt,
        Optional<Instant> finishedAt
) {
}
