package software.ulpgc.chess.application.ports;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface AnalyticsStore {

    Set<String> processedEventIds();

    Optional<GameRecord> findGame(String gameId);

    Optional<PlayerStats> findStats(String playerId);

    void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> stats);

    List<GameRecord> gamesOf(String playerId);
}
