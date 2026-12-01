package tests.securityTest;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.infrastructure.adapters.security.BCryptPasswordVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordVerifierTest {

    private static final String PASSWORD = "secreto123";
    // Hash como el que guarda register-service (coste 12).
    private static final String HASH = BCrypt.withDefaults().hashToString(12, PASSWORD.toCharArray());

    private final BCryptPasswordVerifier verifier = new BCryptPasswordVerifier();

    @Test
    @DisplayName("La contraseña correcta coincide con su hash")
    void correctPasswordMatches() {
        assertThat(verifier.matches(PASSWORD, HASH)).isTrue();
    }

    @Test
    @DisplayName("Una contraseña incorrecta no coincide")
    void wrongPasswordDoesNotMatch() {
        assertThat(verifier.matches("secreto124", HASH)).isFalse();
    }
}
