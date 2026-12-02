package tests.usecaseTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.usecases.RegisterUserUseCase;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterUserUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");
    private static final String PASSWORD = "secreto123";

    private final InMemoryUserStore store = new InMemoryUserStore();
    private final RegisterUserUseCase useCase =
            new RegisterUserUseCase(password -> "hashed:" + password, store, () -> NOW);

    private UseCase.Output register(String username, String password) {
        Map<String, String> params = new HashMap<>();
        if (username != null) params.put("username", username);
        if (password != null) params.put("password", password);
        return useCase.execute(params::get);
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Registro válido: 201 con el id; guarda usuario, fecha del reloj y el hash, nunca la contraseña en claro")
    void validRegistration() {
        UseCase.Output output = register("ana", PASSWORD);

        assertThat(output.status()).isEqualTo(201);
        InMemoryUserStore.Saved saved = store.find("ana").orElseThrow();
        assertThat(body(output)).isEqualTo("{\"id\":\"" + saved.user().id() + "\"}");
        assertThat(saved.user().username()).isEqualTo("ana");
        assertThat(saved.user().createdAt()).isEqualTo(NOW);
        assertThat(saved.passwordHash()).isEqualTo("hashed:" + PASSWORD);
    }

    @Test
    @DisplayName("Username repetido: 409 y el primer usuario queda intacto")
    void duplicateUsername() {
        register("ana", PASSWORD);
        InMemoryUserStore.Saved first = store.find("ana").orElseThrow();

        UseCase.Output output = register("ana", "otraClave99");

        assertThat(output.status()).isEqualTo(409);
        assertThat(body(output)).contains("username already exists");
        assertThat(store.find("ana")).contains(first);
    }

    @Test
    @DisplayName("Dos usuarios distintos reciben ids distintos")
    void differentUsersGetDifferentIds() {
        assertThat(register("ana", PASSWORD).status()).isEqualTo(201);
        assertThat(register("luis", PASSWORD).status()).isEqualTo(201);

        assertThat(store.find("ana").orElseThrow().user().id())
                .isNotEqualTo(store.find("luis").orElseThrow().user().id());
    }

    @Test
    @DisplayName("Sin username: 400 y no guarda nada")
    void missingUsername() {
        UseCase.Output output = register(null, PASSWORD);

        assertThat(output.status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }

    @Test
    @DisplayName("Username en blanco: 400")
    void blankUsername() {
        assertThat(register("   ", PASSWORD).status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }

    @Test
    @DisplayName("Username de 30 caracteres: 201; de 31: 400")
    void usernameLengthLimit() {
        assertThat(register("a".repeat(30), PASSWORD).status()).isEqualTo(201);
        assertThat(register("b".repeat(31), PASSWORD).status()).isEqualTo(400);
    }

    @Test
    @DisplayName("Username de 2 caracteres: 400; de 3: 201")
    void usernameMinimumLength() {
        assertThat(register("an", PASSWORD).status()).isEqualTo(400);
        assertThat(register("ana", PASSWORD).status()).isEqualTo(201);
    }

    @Test
    @DisplayName("Username con letras, números, '_', '.' y '-': 201")
    void usernameAllowedCharacters() {
        assertThat(register("Ana_Lopez.99-x", PASSWORD).status()).isEqualTo(201);
    }

    @Test
    @DisplayName("Username con espacio, comilla, salto de línea o no ASCII: 400 y no guarda nada")
    void usernameForbiddenCharacters() {
        assertThat(register("ana lopez", PASSWORD).status()).isEqualTo(400);
        assertThat(register("ana\"x", PASSWORD).status()).isEqualTo(400);
        assertThat(register("ana\nx", PASSWORD).status()).isEqualTo(400);
        assertThat(register("añadido", PASSWORD).status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }

    @Test
    @DisplayName("Sin password: 400 y no guarda nada")
    void missingPassword() {
        UseCase.Output output = register("ana", null);

        assertThat(output.status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }

    @Test
    @DisplayName("Password de 7 caracteres: 400; de 8: 201")
    void passwordMinimumLength() {
        assertThat(register("ana", "1234567").status()).isEqualTo(400);
        assertThat(register("ana", "12345678").status()).isEqualTo(201);
    }

    @Test
    @DisplayName("Password de solo espacios (8): 400, porque el login la rechazaría")
    void blankPassword() {
        UseCase.Output output = register("ana", " ".repeat(8));

        assertThat(output.status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }

    @Test
    @DisplayName("Password con espacios dentro: 201")
    void passwordWithInnerSpaces() {
        assertThat(register("ana", "mi clave segura").status()).isEqualTo(201);
    }

    @Test
    @DisplayName("Password de 72 bytes: 201; de 73: 400 (límite de bcrypt)")
    void passwordMaximumBytes() {
        assertThat(register("ana", "x".repeat(72)).status()).isEqualTo(201);
        assertThat(register("luis", "x".repeat(73)).status()).isEqualTo(400);
    }

    @Test
    @DisplayName("Password de 37 'ñ' (37 caracteres, 74 bytes): 400, se cuentan bytes y no caracteres")
    void passwordLimitCountsBytesNotCharacters() {
        UseCase.Output output = register("ana", "ñ".repeat(37));

        assertThat(output.status()).isEqualTo(400);
        assertThat(store.size()).isZero();
    }
}
