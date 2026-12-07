package tests.usecaseTest;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Doble de los marts (MySQL): tres colecciones en memoria. */
class InMemoryAnalyticsStore implements AnalyticsStore {

    final Set<String> processed = new HashSet<>();
    final Map<String, GameRecord> games = new HashMap<>();
    final Map<String, PlayerStats> stats = new HashMap<>();

    @Override
    public Set<String> processedEventIds() {
        return Set.copyOf(processed);
    }

    @Override
    public Optional<GameRecord> findGame(String gameId) {
        return Optional.ofNullable(games.get(gameId));
    }

    @Override
    public Optional<PlayerStats> findStats(String playerId) {
        return Optional.ofNullable(stats.get(playerId));
    }

    @Override
    public void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> newStats) {
        processed.add(eventId);
        game.ifPresent(g -> games.put(g.gameId(), g));
        newStats.forEach(s -> stats.put(s.playerId(), s));
    }

    @Override
    public List<GameRecord> gamesOf(String playerId) {
        return games.values().stream()
                .filter(game -> game.colorOf(playerId).isPresent())
                .sorted(Comparator.comparing(GameRecord::createdAt).reversed())
                .toList();
    }
}
