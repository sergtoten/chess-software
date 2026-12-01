package software.ulpgc.chess.infrastructure.adapters.security;

import at.favre.lib.crypto.bcrypt.BCrypt;
import software.ulpgc.chess.application.ports.security.PasswordVerifier;

public class BCryptPasswordVerifier implements PasswordVerifier {
    @Override
    public boolean matches(String password, String hash) {
        return BCrypt.verifyer().verify(password.toCharArray(), hash).verified;
    }
}
