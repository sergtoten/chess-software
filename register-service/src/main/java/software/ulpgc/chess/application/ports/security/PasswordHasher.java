package software.ulpgc.chess.application.ports.security;

public interface PasswordHasher {
    String hash(String password);
}
