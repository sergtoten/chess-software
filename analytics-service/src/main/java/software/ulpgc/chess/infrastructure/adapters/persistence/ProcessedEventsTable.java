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

    private final PreparedStatement select;
    private final PreparedStatement insert;

    ProcessedEventsTable(Connection connection) throws SQLException {
        this.select = connection.prepareStatement(SELECT);
        this.insert = connection.prepareStatement(INSERT);
    }

    Set<String> ids() throws SQLException {
        try (ResultSet rows = select.executeQuery()) {
            Set<String> ids = new HashSet<>();
            while (rows.next()) ids.add(rows.getString(1));
            return ids;
        }
    }

    void mark(String eventId) throws SQLException {
        insert.setString(1, eventId);
        insert.executeUpdate();
    }
}
