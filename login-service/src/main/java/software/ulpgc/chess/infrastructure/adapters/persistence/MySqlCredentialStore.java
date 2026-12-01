package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;

import java.io.IOException;
import java.sql.*;
import java.util.Optional;

public class MySqlCredentialStore implements CredentialStore {

    private final Connection connection;
    private final PreparedStatement byUsername;


    private static final String SELECT_CREDENTIAL_BY_USERNAME =  """
    SELECT u.id, c.password_hash FROM users u JOIN credentials c ON c.user_id = u.id WHERE u.username = ?
    """;
    private MySqlCredentialStore(Connection connection) throws SQLException {
        this.connection = connection;
        this.byUsername = connection.prepareStatement(SELECT_CREDENTIAL_BY_USERNAME);
    }

    public static MySqlCredentialStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlCredentialStore(DriverManager.getConnection(url, dbUser, dbPassword));
    }
    @Override
    public synchronized Optional<StoredCredentials> findByUsername(String username) {
        try {
            byUsername.setString(1, username);
            try (ResultSet resultSet = byUsername.executeQuery()) {
                if (!resultSet.next()) return Optional.empty();
                return Optional.of(toStoredCredentials(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static StoredCredentials toStoredCredentials(ResultSet resultSet) throws SQLException {
        return new StoredCredentials(resultSet.getString(1), resultSet.getString(2));
    }
}
