package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.User;
import software.ulpgc.chess.application.ports.persistence.UserStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

public class MySqlUserStore implements UserStore {

    private static final int DUPLICATE_ENTRY = 1062;

    private static final String INSERT_USER =
            "INSERT INTO users (id, username, created_at) VALUES (?, ?, ?)";
    private static final String INSERT_CREDENTIALS =
            "INSERT INTO credentials (user_id, password_hash) VALUES (?, ?)";

    private final MySqlConnection connection;

    public static MySqlUserStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlUserStore(MySqlConnection.createWith(url, dbUser, dbPassword));
    }

    private MySqlUserStore(MySqlConnection connection) {
        this.connection = connection;
    }

    @Override
    public synchronized boolean save(User user, String passwordHash) {
        try {
            return saveIn(connection.get(), user, passwordHash);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean saveIn(Connection transaction, User user, String passwordHash) throws SQLException {
        transaction.setAutoCommit(false);
        try {
            insertUser(transaction, user);
            insertCredentials(transaction, user.id(), passwordHash);
            transaction.commit();
            return true;
        } catch (SQLException e) {
            transaction.rollback();
            if (e.getErrorCode() == DUPLICATE_ENTRY) return false;
            throw e;
        }
    }

    private void insertUser(Connection transaction, User user) throws SQLException {
        try (PreparedStatement users = transaction.prepareStatement(INSERT_USER)) {
            users.setString(1, user.id());
            users.setString(2, user.username());
            users.setTimestamp(3, Timestamp.from(user.createdAt()));
            users.executeUpdate();
        }
    }

    private void insertCredentials(Connection transaction, String userId, String passwordHash) throws SQLException {
        try (PreparedStatement credentials = transaction.prepareStatement(INSERT_CREDENTIALS)) {
            credentials.setString(1, userId);
            credentials.setString(2, passwordHash);
            credentials.executeUpdate();
        }
    }
}
