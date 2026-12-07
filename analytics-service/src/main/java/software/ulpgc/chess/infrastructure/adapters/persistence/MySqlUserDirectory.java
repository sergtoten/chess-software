package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.ports.UserDirectory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Nombre de un usuario, leído de la tabla users de la base de autenticación.
 * La cuenta analytics solo puede leer las columnas id y username (GRANT por columnas).
 */
public class MySqlUserDirectory implements UserDirectory {

    private static final String SELECT_USERNAME_BY_ID = "SELECT username FROM users WHERE id = ?";

    private final PreparedStatement byId;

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
            try (ResultSet rows = byId.executeQuery()) {
                return rows.next() ? Optional.of(rows.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
