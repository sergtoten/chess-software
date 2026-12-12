package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class MySqlAnalyticsStore implements AnalyticsStore {

    private final Connection connection;
    private final ProcessedEventsTable processedEvents;
    private final GamesTable games;
    private final PlayerStatsTable playerStats;

    private MySqlAnalyticsStore(Connection connection) throws SQLException {
        this.connection = connection;
        this.processedEvents = new ProcessedEventsTable(connection);
        this.games = new GamesTable(connection);
        this.playerStats = new PlayerStatsTable(connection);
    }

    public static MySqlAnalyticsStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlAnalyticsStore(DriverManager.getConnection(url, dbUser, dbPassword));
    }

    @Override
    public synchronized Set<String> processedEventIds() {
        return query(processedEvents::ids);
    }

    @Override
    public synchronized Optional<GameRecord> findGame(String gameId) {
        return query(() -> games.find(gameId));
    }

    @Override
    public synchronized Optional<PlayerStats> findStats(String playerId) {
        return query(() -> playerStats.find(playerId));
    }

    @Override
    public synchronized List<GameRecord> gamesOf(String playerId) {
        return query(() -> games.of(playerId));
    }

    @Override
    public synchronized void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> stats) {
        try {
            connection.setAutoCommit(false);
            try {
                processedEvents.mark(eventId);
                if (game.isPresent()) games.save(game.get());
                for (PlayerStats item : stats) playerStats.save(item);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static <T> T query(SqlQuery<T> query) {
        try {
            return query.run();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @FunctionalInterface
    private interface SqlQuery<T> {
        T run() throws SQLException;
    }
}
