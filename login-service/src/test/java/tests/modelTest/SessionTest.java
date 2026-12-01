package tests.modelTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.model.Session;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class SessionTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    @DisplayName("start: caduca 24 h después de ahora")
    void startExpiresIn24Hours() {
        Session session = Session.start("t", "u1", NOW);

        assertThat(session).isEqualTo(new Session("t", "u1", NOW.plus(Duration.ofHours(24))));
    }

    @Test
    @DisplayName("isExpiredAt: válida justo antes; caducada en el instante exacto y después")
    void expirationBoundary() {
        Session session = new Session("t", "u1", NOW);

        assertThat(session.isExpiredAt(NOW.minusMillis(1))).isFalse();
        assertThat(session.isExpiredAt(NOW)).isTrue();
        assertThat(session.isExpiredAt(NOW.plusSeconds(1))).isTrue();
    }
}
