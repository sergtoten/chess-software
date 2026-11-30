package tests.securityTest;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.infrastructure.adapters.security.BCryptPasswordHasher;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordHasherTest {

    private static final String PASSWORD = "secreto123";

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();

    private static boolean verify(String password, String hash) {
        return BCrypt.verifyer().verify(password.toCharArray(), hash).verified;
    }

    @Test
    @DisplayName("El hash es bcrypt con coste 12, mide 60 caracteres y se verifica con la contraseña correcta")
    void hashIsVerifiableBcrypt() {
        String hash = hasher.hash(PASSWORD);

        assertThat(hash).startsWith("$2a$12$").hasSize(60).doesNotContain(PASSWORD);
        assertThat(verify(PASSWORD, hash)).isTrue();
    }

    @Test
    @DisplayName("Una contraseña incorrecta no se verifica")
    void wrongPasswordDoesNotVerify() {
        String hash = hasher.hash(PASSWORD);

        assertThat(verify("secreto124", hash)).isFalse();
    }

    @Test
    @DisplayName("La misma contraseña da hashes distintos (sal aleatoria)")
    void samePasswordGivesDifferentHashes() {
        assertThat(hasher.hash(PASSWORD)).isNotEqualTo(hasher.hash(PASSWORD));
    }
}
