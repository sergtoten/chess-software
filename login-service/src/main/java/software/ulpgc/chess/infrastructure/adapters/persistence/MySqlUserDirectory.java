package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.ports.persistence.UserDirectory;

import java.sql.*;
import java.util.Optional;

public class MySqlUserDirectory implements UserDirectory {
    private final PreparedStatement byId;

    private static final String SELECT_USERNAME_BY_ID="""
    SELECT username FROM users WHERE id = ?
    """;
    private MySqlUserDirectory(Connection connection) throws SQLException {
        this.byId = connection.prepareStatement(SELECT_USERNAME_BY_ID);
    }

    public static MySqlUserDirectory createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlUserDirectory(DriverManager.getConnection(url, dbUser, dbPassword));
    }
    @Override
    public synchronized Optional<String> usernameOf(String userId) {
        try {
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
