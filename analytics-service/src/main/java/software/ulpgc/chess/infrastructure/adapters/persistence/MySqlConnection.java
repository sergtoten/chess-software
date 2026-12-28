package software.ulpgc.chess.infrastructure.adapters.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class MySqlConnection {

    private static final int TIMEOUT_SECONDS = 2;

    private final String url;
    private final String dbUser;
    private final String dbPassword;
    private Connection connection;

    private MySqlConnection(String url, String dbUser, String dbPassword) throws SQLException {
        this.url = url;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.connection = open();
    }

    static MySqlConnection createWith(String url, String dbUser, String dbPassword) throws SQLException {
        return new MySqlConnection(url, dbUser, dbPassword);
    }

    Connection get() throws SQLException {
        if (!connection.isValid(TIMEOUT_SECONDS)) connection = open();
        return connection;
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, dbUser, dbPassword);
    }
}
