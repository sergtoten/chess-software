package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class MySqlAnalyticsStore implements AnalyticsStore {

    private final MySqlConnection connection;
    private final ProcessedEventsTable processedEvents = new ProcessedEventsTable();
    private final GamesTable games = new GamesTable();
    private final PlayerStatsTable playerStats = new PlayerStatsTable();

    private MySqlAnalyticsStore(MySqlConnection connection) {
        this.connection = connection;
    }

    public static MySqlAnalyticsStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlAnalyticsStore(MySqlConnection.createWith(url, dbUser, dbPassword));
    }

    @Override
    public synchronized Set<String> processedEventIds() {
        return query(processedEvents::ids);
    }

    @Override
    public synchronized Optional<GameRecord> findGame(String gameId) {
        return query(current -> games.find(current, gameId));
    }

    @Override
    public synchronized Optional<PlayerStats> findStats(String playerId) {
        return query(current -> playerStats.find(current, playerId));
    }

    @Override
    public synchronized List<GameRecord> gamesOf(String playerId) {
        return query(current -> games.of(current, playerId));
    }

    @Override
    public synchronized void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> stats) {
        try {
            applyIn(connection.get(), eventId, game, stats);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void applyIn(Connection transaction, String eventId, Optional<GameRecord> game, List<PlayerStats> stats)
            throws SQLException {
        transaction.setAutoCommit(false);
        try {
            processedEvents.mark(transaction, eventId);
            if (game.isPresent()) games.save(transaction, game.get());
            for (PlayerStats item : stats) playerStats.save(transaction, item);
            transaction.commit();
        } catch (SQLException e) {
            transaction.rollback();
            throw e;
        } finally {
            transaction.setAutoCommit(true);
        }
    }

    private <T> T query(SqlQuery<T> query) {
        try {
            return query.run(connection.get());
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @FunctionalInterface
    private interface SqlQuery<T> {
        T run(Connection connection) throws SQLException;
    }
}
