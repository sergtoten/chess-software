package software.ulpgc.chess.infrastructure.adapters.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

final class ProcessedEventsTable {

    private static final String SELECT = "SELECT event_id FROM processed_events";
    private static final String INSERT = "INSERT INTO processed_events (event_id) VALUES (?)";

    Set<String> ids(Connection connection) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(SELECT)) {
            try (ResultSet rows = select.executeQuery()) {
                Set<String> ids = new HashSet<>();
                while (rows.next()) ids.add(rows.getString(1));
                return ids;
            }
        }
    }

    void mark(Connection connection, String eventId) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, eventId);
            insert.executeUpdate();
        }
    }
}
