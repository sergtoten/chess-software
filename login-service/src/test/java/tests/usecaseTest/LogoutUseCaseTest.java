package tests.usecaseTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.Session;
import software.ulpgc.chess.application.usecases.LogoutUseCase;
import software.ulpgc.chess.application.usecases.VerifySessionUseCase;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LogoutUseCaseTest {

    private static final Instant LOGIN_TIME = Instant.parse("2026-12-01T10:00:00Z");
    private static final String TOKEN = "token-1";
    private static final String USER_ID = "u1";
    private static final Session SESSION = Session.start(TOKEN, USER_ID, LOGIN_TIME);

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final LogoutUseCase useCase = new LogoutUseCase(sessions);

    @BeforeEach
    void loggedIn() {
        sessions.save(SESSION);
    }

    private static UseCase.Input tokenInput(String token) {
        Map<String, String> params = new HashMap<>();
        if (token != null) params.put("token", token);
        return params::get;
    }

    private UseCase.Output logout(String token) {
        return useCase.execute(tokenInput(token));
    }

    @Test
    @DisplayName("Logout de una sesión existente: 200 y la sesión se borra")
    void validLogout() {
        UseCase.Output output = logout(TOKEN);

        assertThat(output.status()).isEqualTo(200);
        assertThat(sessions.find(TOKEN)).isEmpty();
        assertThat(sessions.size()).isZero();
    }

    @Test
    @DisplayName("Solo borra la sesión de ese token (otro dispositivo sigue conectado)")
    void onlyDeletesThatSession() {
        Session other = Session.start("token-2", USER_ID, LOGIN_TIME);
        sessions.save(other);

        logout(TOKEN);

        assertThat(sessions.find(TOKEN)).isEmpty();
        assertThat(sessions.find("token-2")).contains(other);
    }

    @Test
    @DisplayName("Token inexistente: 200 y el store no cambia (no delata si existía)")
    void unknownToken() {
        UseCase.Output output = logout("token-inventado");

        assertThat(output.status()).isEqualTo(200);
        assertThat(sessions.find(TOKEN)).contains(SESSION);
        assertThat(sessions.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Sesión caducada: 200 y se borra igualmente")
    void expiredSession() {
        Session expired = new Session("token-old", USER_ID, LOGIN_TIME.minusSeconds(1));
        sessions.save(expired);

        UseCase.Output output = logout("token-old");

        assertThat(output.status()).isEqualTo(200);
        assertThat(sessions.find("token-old")).isEmpty();
    }

    @Test
    @DisplayName("Sin token: 401 y el store no cambia")
    void missingToken() {
        UseCase.Output output = logout(null);

        assertThat(output.status()).isEqualTo(401);
        assertThat(sessions.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Token en blanco: 401 y el store no cambia")
    void blankToken() {
        UseCase.Output output = logout("   ");

        assertThat(output.status()).isEqualTo(401);
        assertThat(sessions.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Tras el logout, verificar ese token da 401")
    void tokenIsInvalidAfterLogout() {
        InMemoryUserDirectory users = new InMemoryUserDirectory();
        users.add(USER_ID, "ana");
        VerifySessionUseCase verify = new VerifySessionUseCase(sessions, () -> LOGIN_TIME, users);
        assertThat(verify.execute(tokenInput(TOKEN)).status()).isEqualTo(200);

        logout(TOKEN);

        assertThat(verify.execute(tokenInput(TOKEN)).status()).isEqualTo(401);
    }
}
