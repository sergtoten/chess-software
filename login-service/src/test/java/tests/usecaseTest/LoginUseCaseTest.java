package tests.usecaseTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.usecases.LoginUseCase;
import software.ulpgc.chess.application.usecases.support.Authenticator;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class LoginUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String USER_ID = "u1";
    private static final String PASSWORD = "secreto123";
    private static final String INVALID_BODY = "{\"error\":\"invalid username or password\"}";

    private final InMemoryCredentialStore credentials = new InMemoryCredentialStore();
    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final CountingPasswordVerifier verifier = new CountingPasswordVerifier();
    private final AtomicInteger tokens = new AtomicInteger();
    private final LoginUseCase useCase = new LoginUseCase(
            new Authenticator(credentials, verifier), () -> "token-" + tokens.incrementAndGet(), sessions, () -> NOW);

    @BeforeEach
    void registerAna() {
        credentials.add("ana", USER_ID, CountingPasswordVerifier.hashOf(PASSWORD));
    }

    private UseCase.Output login(String username, String password) {
        Map<String, String> params = new HashMap<>();
        if (username != null) params.put("username", username);
        if (password != null) params.put("password", password);
        return useCase.execute(params::get);
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Login correcto: 200 con token y userId; sesión guardada que caduca a las 24 h")
    void validLogin() {
        UseCase.Output output = login("ana", PASSWORD);

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"token\":\"token-1\",\"userId\":\"u1\"}");
        assertThat(sessions.find("token-1"))
                .contains(new Session("token-1", USER_ID, NOW.plus(Duration.ofHours(24))));
    }

    @Test
    @DisplayName("Contraseña incorrecta: 401 y no se crea sesión")
    void wrongPassword() {
        UseCase.Output output = login("ana", "otraClave99");

        assertThat(output.status()).isEqualTo(401);
        assertThat(body(output)).isEqualTo(INVALID_BODY);
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Usuario inexistente: 401 con el mismo cuerpo que una contraseña incorrecta")
    void unknownUserLooksLikeWrongPassword() {
        UseCase.Output unknown = login("nadie", PASSWORD);
        UseCase.Output wrong = login("ana", "otraClave99");

        assertThat(unknown.status()).isEqualTo(wrong.status()).isEqualTo(401);
        assertThat(body(unknown)).isEqualTo(body(wrong));
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Usuario inexistente: se verifica igualmente (contra el hash falso) para tardar lo mismo")
    void unknownUserStillVerifiesPassword() {
        login("nadie", PASSWORD);

        assertThat(verifier.verifiedHashes()).hasSize(1);
        assertThat(verifier.verifiedHashes().getFirst()).startsWith("$2a$12$");
    }

    @Test
    @DisplayName("Sin username: 400, sin verificar ni crear sesión")
    void missingUsername() {
        UseCase.Output output = login(null, PASSWORD);

        assertThat(output.status()).isEqualTo(400);
        assertThat(verifier.verifiedHashes()).isEmpty();
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Sin password: 400")
    void missingPassword() {
        UseCase.Output output = login("ana", null);

        assertThat(output.status()).isEqualTo(400);
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Username o password en blanco: 400")
    void blankFields() {
        assertThat(login("   ", PASSWORD).status()).isEqualTo(400);
        assertThat(login("ana", "   ").status()).isEqualTo(400);
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Password de 73 bytes: 401 sin llamar al verificador (bcrypt lanzaría una excepción)")
    void passwordTooLong() {
        UseCase.Output output = login("ana", "x".repeat(73));

        assertThat(output.status()).isEqualTo(401);
        assertThat(body(output)).isEqualTo(INVALID_BODY);
        assertThat(verifier.verifiedHashes()).isEmpty();
    }

    @Test
    @DisplayName("Dos logins del mismo usuario: dos sesiones distintas (varios dispositivos)")
    void twoLoginsTwoSessions() {
        assertThat(login("ana", PASSWORD).status()).isEqualTo(200);
        assertThat(login("ana", PASSWORD).status()).isEqualTo(200);

        assertThat(sessions.size()).isEqualTo(2);
        assertThat(sessions.find("token-1")).isPresent();
        assertThat(sessions.find("token-2")).isPresent();
    }
}
