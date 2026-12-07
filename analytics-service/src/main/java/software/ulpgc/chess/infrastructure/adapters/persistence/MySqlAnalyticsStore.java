package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.ports.AnalyticsStore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Los data marts en MySQL (base analytics). Mismo estilo que los adaptadores de login-service. */
public class MySqlAnalyticsStore implements AnalyticsStore {

    private static final String GAME_COLUMNS =
            "game_id, white_id, black_id, status, moves_count, result, reason, created_at, finished_at";

    private static final String SELECT_PROCESSED = "SELECT event_id FROM processed_events";
    private static final String INSERT_PROCESSED = "INSERT INTO processed_events (event_id) VALUES (?)";
    private static final String SELECT_GAME = "SELECT " + GAME_COLUMNS + " FROM games_history WHERE game_id = ?";
    private static final String SELECT_GAMES_OF = "SELECT " + GAME_COLUMNS
            + " FROM games_history WHERE white_id = ? OR black_id = ? ORDER BY created_at DESC";
    private static final String UPSERT_GAME = "INSERT INTO games_history (" + GAME_COLUMNS + ")"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) AS new ON DUPLICATE KEY UPDATE"
            + " white_id = new.white_id, black_id = new.black_id, status = new.status,"
            + " moves_count = new.moves_count, result = new.result, reason = new.reason, finished_at = new.finished_at";
    private static final String SELECT_STATS = "SELECT played, wins, losses, draws FROM player_stats WHERE player_id = ?";
    private static final String UPSERT_STATS = "INSERT INTO player_stats (player_id, played, wins, losses, draws)"
            + " VALUES (?, ?, ?, ?, ?) AS new ON DUPLICATE KEY UPDATE"
            + " played = new.played, wins = new.wins, losses = new.losses, draws = new.draws";

    private final Connection connection;
    private final PreparedStatement selectProcessed;
    private final PreparedStatement insertProcessed;
    private final PreparedStatement selectGame;
    private final PreparedStatement selectGamesOf;
    private final PreparedStatement upsertGame;
    private final PreparedStatement selectStats;
    private final PreparedStatement upsertStats;

    private MySqlAnalyticsStore(Connection connection) throws SQLException {
        this.connection = connection;
        this.selectProcessed = connection.prepareStatement(SELECT_PROCESSED);
        this.insertProcessed = connection.prepareStatement(INSERT_PROCESSED);
        this.selectGame = connection.prepareStatement(SELECT_GAME);
        this.selectGamesOf = connection.prepareStatement(SELECT_GAMES_OF);
        this.upsertGame = connection.prepareStatement(UPSERT_GAME);
        this.selectStats = connection.prepareStatement(SELECT_STATS);
        this.upsertStats = connection.prepareStatement(UPSERT_STATS);
    }

    public static MySqlAnalyticsStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlAnalyticsStore(DriverManager.getConnection(url, dbUser, dbPassword));
    }

    @Override
    public synchronized Set<String> processedEventIds() {
        try (ResultSet rows = selectProcessed.executeQuery()) {
            Set<String> ids = new HashSet<>();
            while (rows.next()) ids.add(rows.getString(1));
            return ids;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized Optional<GameRecord> findGame(String gameId) {
        try {
            selectGame.setString(1, gameId);
            try (ResultSet rows = selectGame.executeQuery()) {
                return rows.next() ? Optional.of(toGame(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized Optional<PlayerStats> findStats(String playerId) {
        try {
            selectStats.setString(1, playerId);
            try (ResultSet rows = selectStats.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                return Optional.of(new PlayerStats(playerId, rows.getInt(1), rows.getInt(2), rows.getInt(3), rows.getInt(4)));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized void apply(String eventId, Optional<GameRecord> game, List<PlayerStats> stats) {
        try {
            connection.setAutoCommit(false);
            try {
                markProcessed(eventId);
                if (game.isPresent()) saveGame(game.get());
                for (PlayerStats playerStats : stats) saveStats(playerStats);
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

    @Override
    public synchronized List<GameRecord> gamesOf(String playerId) {
        try {
            selectGamesOf.setString(1, playerId);
            selectGamesOf.setString(2, playerId);
            try (ResultSet rows = selectGamesOf.executeQuery()) {
                List<GameRecord> games = new ArrayList<>();
                while (rows.next()) games.add(toGame(rows));
                return games;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void markProcessed(String eventId) throws SQLException {
        insertProcessed.setString(1, eventId);
        insertProcessed.executeUpdate();
    }

    private void saveGame(GameRecord game) throws SQLException {
        upsertGame.setString(1, game.gameId());
        upsertGame.setString(2, game.whiteId().orElse(null));
        upsertGame.setString(3, game.blackId().orElse(null));
        upsertGame.setString(4, game.status());
        upsertGame.setInt(5, game.movesCount());
        upsertGame.setString(6, game.result().map(Enum::name).orElse(null));
        upsertGame.setString(7, game.reason().orElse(null));
        upsertGame.setTimestamp(8, Timestamp.from(game.createdAt()));
        if (game.finishedAt().isPresent()) upsertGame.setTimestamp(9, Timestamp.from(game.finishedAt().get()));
        else upsertGame.setNull(9, Types.TIMESTAMP);
        upsertGame.executeUpdate();
    }

    private void saveStats(PlayerStats stats) throws SQLException {
        upsertStats.setString(1, stats.playerId());
        upsertStats.setInt(2, stats.played());
        upsertStats.setInt(3, stats.wins());
        upsertStats.setInt(4, stats.losses());
        upsertStats.setInt(5, stats.draws());
        upsertStats.executeUpdate();
    }

    private GameRecord toGame(ResultSet rows) throws SQLException {
        return new GameRecord(
                rows.getString("game_id"),
                Optional.ofNullable(rows.getString("white_id")),
                Optional.ofNullable(rows.getString("black_id")),
                rows.getString("status"),
                rows.getInt("moves_count"),
                Optional.ofNullable(rows.getString("result")).map(GameResult::valueOf),
                Optional.ofNullable(rows.getString("reason")),
                rows.getTimestamp("created_at").toInstant(),
                Optional.ofNullable(rows.getTimestamp("finished_at")).map(Timestamp::toInstant));
    }
}
