package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.User;
import software.ulpgc.chess.application.ports.persistence.UserStore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

// Las tablas las crea mysql/init/01-schema.sql; aquí solo se insertan filas.
public class MySqlUserStore implements UserStore {

    private static final int DUPLICATE_ENTRY = 1062;

    private static final String INSERT_USER =
            "INSERT INTO users (id, username, created_at) VALUES (?, ?, ?)";
    private static final String INSERT_CREDENTIALS =
            "INSERT INTO credentials (user_id, password_hash) VALUES (?, ?)";

    private final Connection connection;
    private final PreparedStatement users;
    private final PreparedStatement credentials;

    public static MySqlUserStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlUserStore(DriverManager.getConnection(url, dbUser, dbPassword));
    }

    private MySqlUserStore(Connection connection) throws SQLException {
        this.connection = connection;
        this.connection.setAutoCommit(false);
        this.users = connection.prepareStatement(INSERT_USER);
        this.credentials = connection.prepareStatement(INSERT_CREDENTIALS);
    }

    @Override
    public synchronized boolean save(User user, String passwordHash) {
        try {
            try {
                insertUser(user);
                insertCredentials(user.id(), passwordHash);
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                if (e.getErrorCode() == DUPLICATE_ENTRY) return false;
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void insertUser(User user) throws SQLException {
        users.setString(1, user.id());
        users.setString(2, user.username());
        users.setTimestamp(3, Timestamp.from(user.createdAt()));
        users.executeUpdate();
    }

    private void insertCredentials(String userId, String passwordHash) throws SQLException {
        credentials.setString(1, userId);
        credentials.setString(2, passwordHash);
        credentials.executeUpdate();
    }
}
