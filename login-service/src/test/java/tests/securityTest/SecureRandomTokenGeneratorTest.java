package tests.securityTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.infrastructure.adapters.security.SecureRandomTokenGenerator;

import static org.assertj.core.api.Assertions.assertThat;

class SecureRandomTokenGeneratorTest {

    private final SecureRandomTokenGenerator generator = new SecureRandomTokenGenerator();

    @Test
    @DisplayName("El token tiene 64 caracteres hexadecimales (cabe en CHAR(64)) y no se repite")
    void tokenIs64HexCharsAndUnique() {
        String first = generator.generate();
        String second = generator.generate();

        assertThat(first).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(second).matches("[0-9a-f]{64}").isNotEqualTo(first);
    }
}
