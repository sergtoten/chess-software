package software.ulpgc.chess.application.ports.security;

public interface PasswordVerifier {

    boolean matches(String password, String hash);

}
