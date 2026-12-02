package tests.usecaseTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.usecases.VerifySessionUseCase;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class VerifySessionUseCaseTest {

    private static final Instant LOGIN_TIME = Instant.parse("2026-12-01T10:00:00Z");
    private static final String TOKEN = "token-1";
    private static final String USER_ID = "u1";
    private static final Session SESSION = Session.start(TOKEN, USER_ID, LOGIN_TIME);

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final InMemoryUserDirectory users = new InMemoryUserDirectory();
    private final AtomicReference<Instant> now = new AtomicReference<>(LOGIN_TIME);
    private final VerifySessionUseCase useCase = new VerifySessionUseCase(sessions, now::get, users);

    @BeforeEach
    void loggedIn() {
        users.add(USER_ID, "ana");
        sessions.save(SESSION);
    }

    private UseCase.Output verify(String token) {
        Map<String, String> params = new HashMap<>();
        if (token != null) params.put("token", token);
        return useCase.execute(params::get);
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Sesión vigente: 200 con el userId y el username")
    void validSession() {
        UseCase.Output output = verify(TOKEN);

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"userId\":\"u1\",\"username\":\"ana\"}");
    }

    @Test
    @DisplayName("Sesión vigente pero el usuario no está en el directorio: 401 con el mismo cuerpo")
    void userWithoutUsername() {
        sessions.save(Session.start("token-huerfano", "u-desconocido", LOGIN_TIME));

        UseCase.Output orphan = verify("token-huerfano");
        UseCase.Output unknown = verify("token-inventado");

        assertThat(orphan.status()).isEqualTo(401);
        assertThat(body(orphan)).isEqualTo(body(unknown));
    }

    @Test
    @DisplayName("Un segundo antes de caducar: 200")
    void oneSecondBeforeExpiry() {
        now.set(SESSION.expiresAt().minusSeconds(1));

        assertThat(verify(TOKEN).status()).isEqualTo(200);
    }

    @Test
    @DisplayName("Justo en expiresAt: 401 (ya está caducada)")
    void exactlyAtExpiry() {
        now.set(SESSION.expiresAt());

        assertThat(verify(TOKEN).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Caducada hace tiempo (25 h después del login): 401")
    void longExpired() {
        now.set(LOGIN_TIME.plus(Duration.ofHours(25)));

        assertThat(verify(TOKEN).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Sesión caducada: se borra del store")
    void expiredSessionIsDeleted() {
        now.set(SESSION.expiresAt());

        verify(TOKEN);

        assertThat(sessions.find(TOKEN)).isEmpty();
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Token inexistente: 401")
    void unknownToken() {
        assertThat(verify("token-inventado").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Inexistente y caducada responden igual (no se delata si el token existió)")
    void unknownLooksLikeExpired() {
        UseCase.Output unknown = verify("token-inventado");
        now.set(SESSION.expiresAt());
        UseCase.Output expired = verify(TOKEN);

        assertThat(unknown.status()).isEqualTo(expired.status()).isEqualTo(401);
        assertThat(body(unknown)).isEqualTo(body(expired));
    }

    @Test
    @DisplayName("Sin token: 401")
    void missingToken() {
        assertThat(verify(null).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Token en blanco: 401")
    void blankToken() {
        assertThat(verify("   ").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Verificar una sesión vigente no la borra ni la cambia")
    void verifyingDoesNotModifySession() {
        verify(TOKEN);

        assertThat(sessions.find(TOKEN)).contains(SESSION);
        assertThat(sessions.size()).isEqualTo(1);
    }
}
