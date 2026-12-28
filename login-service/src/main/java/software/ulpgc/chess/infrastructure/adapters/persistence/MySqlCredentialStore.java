package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.StoredCredentials;
import software.ulpgc.chess.application.ports.persistence.CredentialStore;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class MySqlCredentialStore implements CredentialStore {

    private final MySqlConnection connection;


    private static final String SELECT_CREDENTIAL_BY_USERNAME =  """
    SELECT u.id, c.password_hash FROM users u JOIN credentials c ON c.user_id = u.id WHERE u.username = ?
    """;
    private MySqlCredentialStore(MySqlConnection connection) {
        this.connection = connection;
    }

    public static MySqlCredentialStore createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlCredentialStore(MySqlConnection.createWith(url, dbUser, dbPassword));
    }
    @Override
    public synchronized Optional<StoredCredentials> findByUsername(String username) {
        try (PreparedStatement byUsername = connection.get().prepareStatement(SELECT_CREDENTIAL_BY_USERNAME)) {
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
