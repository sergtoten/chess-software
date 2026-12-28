package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.PlayerStats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

final class PlayerStatsTable {

    private static final String SELECT = "SELECT played, wins, losses, draws FROM player_stats WHERE player_id = ?";
    private static final String UPSERT = "INSERT INTO player_stats (player_id, played, wins, losses, draws)"
            + " VALUES (?, ?, ?, ?, ?) AS new ON DUPLICATE KEY UPDATE"
            + " played = new.played, wins = new.wins, losses = new.losses, draws = new.draws";

    Optional<PlayerStats> find(Connection connection, String playerId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(SELECT)) {
            select.setString(1, playerId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                return Optional.of(new PlayerStats(playerId, rows.getInt(1), rows.getInt(2), rows.getInt(3), rows.getInt(4)));
            }
        }
    }

    void save(Connection connection, PlayerStats stats) throws SQLException {
        try (PreparedStatement upsert = connection.prepareStatement(UPSERT)) {
            upsert.setString(1, stats.playerId());
            upsert.setInt(2, stats.played());
            upsert.setInt(3, stats.wins());
            upsert.setInt(4, stats.losses());
            upsert.setInt(5, stats.draws());
            upsert.executeUpdate();
        }
    }
}
