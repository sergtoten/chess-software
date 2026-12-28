package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.GameResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class GamesTable {

    private static final String COLUMNS =
            "game_id, white_id, black_id, status, moves_count, result, reason, created_at, finished_at";
    private static final String SELECT = "SELECT " + COLUMNS + " FROM games_history WHERE game_id = ?";
    private static final String SELECT_OF = "SELECT " + COLUMNS
            + " FROM games_history WHERE white_id = ? OR black_id = ? ORDER BY created_at DESC";
    private static final String UPSERT = "INSERT INTO games_history (" + COLUMNS + ")"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) AS new ON DUPLICATE KEY UPDATE"
            + " white_id = new.white_id, black_id = new.black_id, status = new.status,"
            + " moves_count = new.moves_count, result = new.result, reason = new.reason, finished_at = new.finished_at";

    Optional<GameRecord> find(Connection connection, String gameId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(SELECT)) {
            select.setString(1, gameId);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() ? Optional.of(toGame(rows)) : Optional.empty();
            }
        }
    }

    List<GameRecord> of(Connection connection, String playerId) throws SQLException {
        try (PreparedStatement selectOf = connection.prepareStatement(SELECT_OF)) {
            selectOf.setString(1, playerId);
            selectOf.setString(2, playerId);
            try (ResultSet rows = selectOf.executeQuery()) {
                List<GameRecord> games = new ArrayList<>();
                while (rows.next()) games.add(toGame(rows));
                return games;
            }
        }
    }

    void save(Connection connection, GameRecord game) throws SQLException {
        try (PreparedStatement upsert = connection.prepareStatement(UPSERT)) {
            upsert.setString(1, game.gameId());
            upsert.setString(2, game.whiteId().orElse(null));
            upsert.setString(3, game.blackId().orElse(null));
            upsert.setString(4, game.status());
            upsert.setInt(5, game.movesCount());
            upsert.setString(6, game.result().map(Enum::name).orElse(null));
            upsert.setString(7, game.reason().orElse(null));
            upsert.setTimestamp(8, Timestamp.from(game.createdAt()));
            if (game.finishedAt().isPresent()) upsert.setTimestamp(9, Timestamp.from(game.finishedAt().get()));
            else upsert.setNull(9, Types.TIMESTAMP);
            upsert.executeUpdate();
        }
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
