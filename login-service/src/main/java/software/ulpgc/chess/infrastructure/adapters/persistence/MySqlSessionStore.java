package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.ports.persistence.SessionStore;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

public class MySqlSessionStore implements SessionStore {

    private final MySqlConnection connection;

    private static final String ADD_SESSION = "INSERT INTO sessions (token, user_id, expires_at) VALUES (?, ?, ?)";
    private static final String FIND_SESSION = "SELECT user_id, expires_at FROM sessions WHERE token = ?";
    private static final String DELETE_SESSION = "DELETE FROM sessions WHERE token = ?";

    private MySqlSessionStore(MySqlConnection connection) {
        this.connection = connection;
    }

    public static MySqlSessionStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlSessionStore(MySqlConnection.createWith(url, dbUser, dbPassword));
    }

    @Override
    public synchronized void save(Session session) {
        try {
            insertSession(session);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized Optional<Session> find(String token) {
        try (PreparedStatement find = connection.get().prepareStatement(FIND_SESSION)) {
            find.setString(1, token);
            try (ResultSet resultSet = find.executeQuery()) {
                if (!resultSet.next()) return Optional.empty();
                return Optional.of(toSession(token, resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized void delete(String token) {
        try {
            deleteSession(token);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Session toSession(String token, ResultSet resultSet) throws SQLException {
        return new Session(
                token,
                resultSet.getString(1),
                resultSet.getTimestamp(2).toInstant()
        );
    }

    private void deleteSession(String token) throws SQLException {
        try (PreparedStatement delete = connection.get().prepareStatement(DELETE_SESSION)) {
            delete.setString(1, token);
            delete.executeUpdate();
        }
    }

    private void insertSession(Session session) throws SQLException {
        try (PreparedStatement insert = connection.get().prepareStatement(ADD_SESSION)) {
            insert.setString(1, session.token());
            insert.setString(2, session.userId());
            insert.setTimestamp(3, Timestamp.from(session.expiresAt()));
            insert.executeUpdate();
        }
    }

}
