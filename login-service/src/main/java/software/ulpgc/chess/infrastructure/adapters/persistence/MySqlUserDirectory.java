package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.ports.persistence.UserDirectory;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class MySqlUserDirectory implements UserDirectory {
    private final MySqlConnection connection;

    private static final String SELECT_USERNAME_BY_ID="""
    SELECT username FROM users WHERE id = ?
    """;
    private MySqlUserDirectory(MySqlConnection connection) {
        this.connection = connection;
    }

    public static MySqlUserDirectory createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlUserDirectory(MySqlConnection.createWith(url, dbUser, dbPassword));
    }
    @Override
    public synchronized Optional<String> usernameOf(String userId) {
        try (PreparedStatement byId = connection.get().prepareStatement(SELECT_USERNAME_BY_ID)) {
            byId.setString(1, userId);
            try (ResultSet resultSet = byId.executeQuery()) {
                if (!resultSet.next()) return Optional.empty();
                return Optional.of(resultSet.getString(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
